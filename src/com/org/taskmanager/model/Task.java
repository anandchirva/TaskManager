package com.org.taskmanager.model;



import java.time.LocalDate;

public final class Task {
    private final int id;
    private final String title;
    private final String description;
    private final boolean completed;
    private final LocalDate dueDate;     // Optional
    private final Priority priority;     // Defaults to MEDIUM
    private final String recurrence;     // Optional
    private final Integer parentId;      // Optional (null for top-level tasks)

    // Package-private constructor: accessible only by TaskBuilder in the same package
    Task(TaskBuilder builder) {
        this.id = builder.getId();
        this.title = builder.getTitle();
        this.description = builder.getDescription();
        this.completed = builder.isCompleted();
        this.dueDate = builder.getDueDate();
        this.priority = builder.getPriority();
        this.recurrence = builder.getRecurrence();
        this.parentId = builder.getParentId();
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return completed; }
    public LocalDate getDueDate() { return dueDate; }
    public Priority getPriority() { return priority; }
    public String getRecurrence() { return recurrence; }
    public Integer getParentId() { return parentId; }

    @Override
    public String toString() {
        return "Task{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", description='" + description + '\'' +
                ", completed=" + completed +
                ", dueDate=" + dueDate +
                ", priority=" + priority +
                ", recurrence='" + recurrence + '\'' +
                ", parentId=" + parentId +
                '}';
    }
}

