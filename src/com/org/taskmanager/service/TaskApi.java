package com.org.taskmanager.service;

import java.util.List;
import java.util.Map;

import com.org.taskmanager.api.ApiResponse;
import com.org.taskmanager.exception.APIException;
import com.org.taskmanager.exception.ErrorResponseFactory;
import com.org.taskmanager.model.PagedResult;
import com.org.taskmanager.model.Task;
import com.org.taskmanager.model.TaskRequest;
import com.org.taskmanager.query.TaskQuery;

public class TaskApi {
	private final TaskService taskService;

    public TaskApi(TaskService taskService) {
        this.taskService = taskService;
    }
    
    public ApiResponse createTask(TaskRequest request, String idempotencyKey) {
        try {
            Task created = taskService.createTask(request, idempotencyKey);
            return new ApiResponse(201, created);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse createTaskFromText(String text, String idempotencyKey) {
        try {
            Task created = taskService.createTaskFromText(text, idempotencyKey);
            return new ApiResponse(201, created);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse getTask(int id) {
        try {
            Task task = taskService.getTask(id);
            return new ApiResponse(200, task);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse listTasks(TaskQuery query) {
        try {
            PagedResult<Task> page = taskService.listTasks(query);
            return new ApiResponse(200, page);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse updateTask(int id, TaskRequest request) {
        try {
            Task updated = taskService.updateTask(id, request);
            return new ApiResponse(200, updated);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse deleteTask(int id) {
        try {
            taskService.deleteTask(id);
            return new ApiResponse(200, Map.of("deleted", true, "id", id));
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse createSubtask(int parentId, TaskRequest request) {
        try {
            Task subtask = taskService.createSubtask(parentId, request);
            return new ApiResponse(201, subtask);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse listSubtasks(int parentId) {
        try {
            List<Task> subtasks = taskService.listSubtasks(parentId);
            return new ApiResponse(200, subtasks);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
    
    public ApiResponse breakDownTask(int id, String idempotencyKey) {
        try {
            List<Task> subtasks = taskService.breakDownTask(id, idempotencyKey);
            return new ApiResponse(201, subtasks);
        } catch (APIException e) {
            return ErrorResponseFactory.from(e);
        } catch (Exception e) {
            return ErrorResponseFactory.fromUnexpected(e);
        }
    }
}
