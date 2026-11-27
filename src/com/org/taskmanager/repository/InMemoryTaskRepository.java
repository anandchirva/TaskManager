package com.org.taskmanager.repository;



import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.org.taskmanager.model.Task;

public class InMemoryTaskRepository implements TaskRepository {
	
	private static  InMemoryTaskRepository INSTANCE;

    private final Map<Integer, Task> storage = new ConcurrentHashMap<>();
    private final AtomicInteger idSequence = new AtomicInteger(1);

    private InMemoryTaskRepository() {}

    public static synchronized InMemoryTaskRepository getInstance() {
    	if (INSTANCE == null) {
    		INSTANCE = new InMemoryTaskRepository();
        }
        return INSTANCE;
    }

    @Override
    public int nextId() {
        return idSequence.getAndIncrement();
    }

    @Override
    public Task save(Task task) {
        storage.put(task.getId(), task);
        return task;
    }

    @Override
    public Optional<Task> findById(int id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Task> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<Task> findByParentId(int parentId) {
        List<Task> subtasks = new ArrayList<>();
        for (Task task : storage.values()) {
            if (Objects.equals(task.getParentId(), parentId)) {
                subtasks.add(task);
            }
        }
        return subtasks;
    }

    @Override
    public synchronized boolean delete(int id) {
        Task removed = storage.remove(id);
        if (removed == null) {
            return false;
        }
        
        storage.values().removeIf(task -> Objects.equals(task.getParentId(), id));
        return true;
    }

    @Override
    public synchronized void clear() {
        storage.clear();
        idSequence.set(1);
    }
}

