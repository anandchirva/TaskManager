package com.org.taskmanager.model;

public record ParsedTask(
	    String title,
	    String description,
	    String dueDate,
	    String recurrence
) {}