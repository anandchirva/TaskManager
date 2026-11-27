package com.org.taskmanager.query;

import com.org.taskmanager.model.Priority;
import com.org.taskmanager.model.Task;

public class PriorityFilter implements TaskFilter{
	
	private final Priority priority; 
	
	public PriorityFilter(Priority priority) {
        this.priority = priority;
    }
	
	@Override
	public boolean matches(Task task) {
		// TODO Auto-generated method stub
		return task.getPriority() == priority;
	}
	
	
}
