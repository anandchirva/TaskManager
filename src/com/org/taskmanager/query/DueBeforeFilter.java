package com.org.taskmanager.query;

import java.time.LocalDate;

import com.org.taskmanager.model.Task;

public class DueBeforeFilter implements TaskFilter {
	
	private final LocalDate cutoffDate;

    public DueBeforeFilter(LocalDate cutoffDate) {
        this.cutoffDate = cutoffDate;
    }
	@Override
	public boolean matches(Task task) {
		// TODO Auto-generated method stub
		return task.getDueDate() != null && !task.getDueDate().isAfter(cutoffDate);
	}
}
