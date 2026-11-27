package com.org.taskmanager.query;

import com.org.taskmanager.model.Task;

public interface TaskFilter {
	boolean matches(Task task);
}
