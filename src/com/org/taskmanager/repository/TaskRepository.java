package com.org.taskmanager.repository;

import java.util.List;
import java.util.Optional;

import com.org.taskmanager.model.Task;

public interface TaskRepository {
    int nextId();
    Task save(Task task);
    Optional<Task> findById(int id);
    List<Task> findAll();
    List<Task> findByParentId(int parentId);
    boolean delete(int id);
    void clear(); 
}
