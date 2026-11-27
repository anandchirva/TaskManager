package com.org.taskmanager.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.org.taskmanager.ai.BreakdownStrategy;
import com.org.taskmanager.ai.TaskParser;
import com.org.taskmanager.exception.BadGatewayException;
import com.org.taskmanager.exception.ConflictException;
import com.org.taskmanager.exception.FieldIssue;
import com.org.taskmanager.exception.NotFoundException;
import com.org.taskmanager.exception.ValidationException;
import com.org.taskmanager.model.PagedResult;
import com.org.taskmanager.model.ParsedTask;
import com.org.taskmanager.model.Priority;
import com.org.taskmanager.model.Task;
import com.org.taskmanager.model.TaskBuilder;
import com.org.taskmanager.model.TaskRequest;
import com.org.taskmanager.observer.TaskEventListener;
import com.org.taskmanager.query.TaskFilter;
import com.org.taskmanager.query.TaskQuery;
import com.org.taskmanager.repository.TaskRepository;
import com.org.taskmanager.store.IdempotencyRecord;
import com.org.taskmanager.store.IdempotencyStore;

public class TaskService {
	private static final DateTimeFormatter STRICT_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final TaskRepository repository;
    private final IdempotencyStore idempotencyStore;
    private final TaskParser taskParser;
    private final BreakdownStrategy breakdownStrategy;
    private final List<TaskEventListener> listeners = new ArrayList<>();

    public TaskService(TaskRepository repository,
                       IdempotencyStore idempotencyStore,
                       TaskParser taskParser,
                       BreakdownStrategy breakdownStrategy) {
        this.repository = repository;
        this.idempotencyStore = idempotencyStore;
        this.taskParser = taskParser;
        this.breakdownStrategy = breakdownStrategy;
    }
    
    public void addListener(TaskEventListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(TaskEventListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(String eventType, Task task) {
        for (TaskEventListener listener : List.copyOf(listeners)) {
            listener.onEvent(eventType, task);
        }
    }
    
    public Task createTask(TaskRequest request, String idempotencyKey) {
        String fingerprint = "CREATE|" + buildRequestFingerprint(request);
        Task cached = (Task) checkIdempotency(idempotencyKey, fingerprint, Task.class);
        if (cached != null) {
            return cached;
        }

        Task validated = validateAndBuild(repository.nextId(), request, null);
        Task saved = repository.save(validated);

        saveIdempotency(idempotencyKey, fingerprint, saved);
        notifyListeners("CREATED", saved);
        return saved;
    }
    
    public Task createTaskFromText(String text, String idempotencyKey) {
        if (text == null || text.isBlank()) {
            throw new ValidationException(List.of(new FieldIssue("text", "must not be empty")));
        }

        String fingerprint = "TEXT|" + text.trim();
        Task cached = (Task) checkIdempotency(idempotencyKey, fingerprint, Task.class);
        if (cached != null) {
            return cached;
        }

        ParsedTask parsed = taskParser.parse(text, LocalDate.now().toString());
        TaskRequest mapped = new TaskRequest(
                parsed.title(),
                parsed.description(),
                "false",
                parsed.dueDate(),
                "MEDIUM",
                parsed.recurrence()
        );

        Task validated;
        try {
            validated = validateAndBuild(repository.nextId(), mapped, null);
        } catch (ValidationException e) {
            throw new BadGatewayException("LLM produced invalid task fields: " + e.getDetails());
        }

        Task saved = repository.save(validated);
        saveIdempotency(idempotencyKey, fingerprint, saved);
        notifyListeners("CREATED", saved);
        return saved;
    }
    
    public Task getTask(int id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Task not found with id: " + id));
    }
    
    public PagedResult<Task> listTasks(TaskQuery query) {
        if (query == null) {
            throw new ValidationException(List.of(new FieldIssue("query", "must not be null")));
        }
        if (query.getPage() < 1 || query.getSize() < 1) {
            throw new ValidationException(List.of(new FieldIssue("pagination", "page and size must be >= 1")));
        }

        // 1. Filter
        List<Task> filtered = new ArrayList<>();
        for (Task task : repository.findAll()) {
            if (matchesAllFilters(task, query.getFilters())) {
                filtered.add(task);
            }
        }

        // 2. Sort
        if (query.getSortStrategy() != null) {
            filtered.sort(query.getSortStrategy());
        }

        // 3. Paginate
        int totalItems = filtered.size();
        int fromIndex = (query.getPage() - 1) * query.getSize();
        if (fromIndex >= totalItems) {
            return new PagedResult<>(List.of(), query.getPage(), query.getSize(), totalItems);
        }

        int toIndex = Math.min(fromIndex + query.getSize(), totalItems);
        return new PagedResult<>(filtered.subList(fromIndex, toIndex), query.getPage(), query.getSize(), totalItems);
    }
    
    public Task updateTask(int id, TaskRequest request) {
        Task existing = getTask(id);
        Task updated = validateAndBuild(id, request, existing.getParentId());
        repository.save(updated);

        notifyListeners("UPDATED", updated);
        if (!existing.isCompleted() && updated.isCompleted()) {
            notifyListeners("COMPLETED", updated);
        }
        return updated;
    }
    
    public void deleteTask(int id) {
        Task existing = getTask(id);
        repository.delete(id);
        notifyListeners("DELETED", existing);
    }
    
    public Task createSubtask(int parentId, TaskRequest request) {
        Task parent = getTask(parentId);
        if (parent.getParentId() != null) {
            throw new ValidationException(List.of(new FieldIssue("parentId", "cannot add a subtask to a subtask")));
        }

        Task subtask = validateAndBuild(repository.nextId(), request, parentId);
        Task saved = repository.save(subtask);
        notifyListeners("CREATED", saved);
        return saved;
    }
    
    public List<Task> listSubtasks(int parentId) {
        getTask(parentId); // Throws 404 if parent does not exist
        return repository.findByParentId(parentId);
    }
    
    public List<Task> breakDownTask(int id, String idempotencyKey) {
        Task parent = getTask(id);
        if (parent.getParentId() != null) {
            throw new ValidationException(List.of(new FieldIssue("id", "cannot break down a task that is already a subtask")));
        }

        String fingerprint = "BREAKDOWN|" + id;
        List<Task> cached = (List<Task>) checkIdempotency(idempotencyKey, fingerprint, List.class);
        if (cached != null) {
            return cached;
        }

        List<TaskRequest> proposals = breakdownStrategy.breakDown(parent);
        if (proposals == null || proposals.isEmpty()) {
            throw new BadGatewayException("Breakdown strategy returned no subtasks");
        }

        // Validate every item before persisting any of them
        List<Task> validatedSubtasks = new ArrayList<>();
        try {
            for (TaskRequest req : proposals) {
                validatedSubtasks.add(validateAndBuild(repository.nextId(), req, id));
            }
        } catch (ValidationException e) {
            throw new BadGatewayException("Model produced an invalid subtask: " + e.getDetails());
        }

        List<Task> savedSubtasks = new ArrayList<>();
        for (Task subtask : validatedSubtasks) {
            Task saved = repository.save(subtask);
            savedSubtasks.add(saved);
            notifyListeners("CREATED", saved);
        }
        List immutableResult = List.copyOf(savedSubtasks);
        saveIdempotency(idempotencyKey, fingerprint, immutableResult);
        return immutableResult;
        }
    
    private boolean matchesAllFilters(Task task, List<TaskFilter> filters) {
    	for (TaskFilter filter : filters) {
    	if (!filter.matches(task)) {
    	return false;
    	}
    	}
    	return true;
    }
    
    private Task validateAndBuild(int id, TaskRequest req, Integer parentId) {
    		if (req == null) {
    			throw new ValidationException(List.of(new FieldIssue("request", "must not be null")));
    		}
    		List issues = new ArrayList<>();
    		
    		if (req.getTitle() == null || req.getTitle().isBlank()) {
    			issues.add(new FieldIssue("title", "must not be empty"));
    		}
    		
    		if (req.getDescription() == null || req.getDescription().isBlank()) {
    			issues.add(new FieldIssue("description", "must not be empty"));
    		}
    		
    		boolean completed = false;
    		
    		if (!"true".equals(req.getCompleted()) && !"false".equals(req.getCompleted())) {
    			issues.add(new FieldIssue("completed", "must be 'true' or 'false'"));
    		} else {
    		completed = Boolean.parseBoolean(req.getCompleted());
    		}
    		LocalDate dueDate = null;
    		if (req.getDueDate() != null && !req.getDueDate().isBlank()) {
    		try {
    			dueDate = LocalDate.parse(req.getDueDate().trim(), STRICT_DATE);
    		} catch (DateTimeParseException e) {
    			issues.add(new FieldIssue("dueDate", "must be a valid YYYY-MM-DD date"));
    		}
    		}
    		Priority priority = Priority.MEDIUM;
    		if (req.getPriority() == null || req.getPriority().isBlank()) {
    			issues.add(new FieldIssue("priority", "must be LOW, MEDIUM, or HIGH"));
    		} else {
    			try {
    				priority = Priority.valueOf(req.getPriority().trim());
    			} catch (IllegalArgumentException e) {
    				issues.add(new FieldIssue("priority", "must be LOW, MEDIUM, or HIGH"));
    			}
    		}
    		if (!issues.isEmpty()) {
    		throw new ValidationException(issues);
    		}
    		String recurrence = (req.getRecurrence() != null && !req.getRecurrence().isBlank())? req.getRecurrence().trim(): null;
    		
    		return new TaskBuilder(id, req.getTitle().trim(), req.getDescription().trim())
    							   .completed(completed)
    							   .dueDate(dueDate)
    							   .priority(priority)
    							   .recurrence(recurrence)
    							   .parentId(parentId)
    							   .build();
    }
    
    private String buildRequestFingerprint(TaskRequest req) {
    	if (req == null) {
    		return "NULL";
    		}
    		return String.join("|",
    				Objects.toString(req.getTitle(), ""),
    				Objects.toString(req.getDescription(), ""),
    				Objects.toString(req.getCompleted(), ""),
    				Objects.toString(req.getDueDate(), ""),
    				Objects.toString(req.getPriority(), ""),
    				Objects.toString(req.getRecurrence(), "")
    				);
    }
    
    private <T> T checkIdempotency(String key, String fingerprint, Class type) {
    	if (key == null || key.isBlank()) {
    	return null;
    	}
    	IdempotencyRecord existing = idempotencyStore.get(key);
    	if (existing != null) {
    	if (existing.fingerprint().equals(fingerprint)) {
    		return (T) type.cast(existing.responseData());
    	}
    	throw new ConflictException("Idempotency key '" + key + "' was already used with a different request");
    	}
    	return null;
    }
    
    private void saveIdempotency(String key, String fingerprint, Object result) {
    	if (key != null && !key.isBlank()) {
    		idempotencyStore.put(key, fingerprint, result);
    	}
    }
    
    
}
