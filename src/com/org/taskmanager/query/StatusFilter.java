package com.org.taskmanager.query;

import java.util.Comparator;

import com.org.taskmanager.model.Task;

public class StatusFilter implements TaskFilter {
	
	private final boolean completed;
	
	public StatusFilter(boolean completed) {
        this.completed = completed;
    }
	
	@Override
	public boolean matches(Task task) {
		// TODO Auto-generated method stub
		return task.isCompleted() == completed;
	}
	
}
