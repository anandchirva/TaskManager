package com.org.taskmanager.model;

import java.time.LocalDate;

public class TaskBuilder {
	private final int id;
    private final String title;
    private final String description;
    private boolean completed = false;
    private LocalDate dueDate = null;
    private Priority priority = Priority.MEDIUM;
    private String recurrence = null;
    private Integer parentId = null;

    // 1. Required-args constructor
    public TaskBuilder(int id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    // 2. All-args constructor
    public TaskBuilder(int id, String title, String description, boolean completed,
                       LocalDate dueDate, Priority priority, String recurrence, Integer parentId) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.completed = completed;
        this.dueDate = dueDate;
        this.priority = priority != null ? priority : Priority.MEDIUM;
        this.recurrence = recurrence;
        this.parentId = parentId;
    }

    // 3. Copy constructor (helpful when updating an immutable Task)
    public TaskBuilder(Task existing) {
        this.id = existing.getId();
        this.title = existing.getTitle();
        this.description = existing.getDescription();
        this.completed = existing.isCompleted();
        this.dueDate = existing.getDueDate();
        this.priority = existing.getPriority();
        this.recurrence = existing.getRecurrence();
        this.parentId = existing.getParentId();
    }

    public TaskBuilder completed(boolean completed) {
        this.completed = completed;
        return this;
    }

    public TaskBuilder dueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
        return this;
    }

    public TaskBuilder priority(Priority priority) {
        this.priority = priority != null ? priority : Priority.MEDIUM;
        return this;
    }

    public TaskBuilder recurrence(String recurrence) {
        this.recurrence = recurrence;
        return this;
    }

    public TaskBuilder parentId(Integer parentId) {
        this.parentId = parentId;
        return this;
    }

    public Task build() {
        return new Task(this);
    }

    // Package-private getters used by Task(TaskBuilder)
    int getId() { return id; }
    String getTitle() { return title; }
    String getDescription() { return description; }
    boolean isCompleted() { return completed; }
    LocalDate getDueDate() { return dueDate; }
    Priority getPriority() { return priority; }
    String getRecurrence() { return recurrence; }
    Integer getParentId() { return parentId; }
}
