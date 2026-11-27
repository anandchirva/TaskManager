package com.org.taskmanager.ai;

import java.util.List;

import com.org.taskmanager.model.Task;
import com.org.taskmanager.model.TaskRequest;

public interface BreakdownStrategy {
	List<TaskRequest> breakDown(Task parentTask);
}
