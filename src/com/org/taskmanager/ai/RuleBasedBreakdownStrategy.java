package com.org.taskmanager.ai;

import java.util.ArrayList;
import java.util.List;

import com.org.taskmanager.model.Task;
import com.org.taskmanager.model.TaskRequest;

public class RuleBasedBreakdownStrategy implements BreakdownStrategy{

	@Override
	public List<TaskRequest> breakDown(Task parentTask) {
		// TODO Auto-generated method stub
		String source = parentTask.getDescription() != null && !parentTask.getDescription().isBlank()
                ? parentTask.getDescription()
                : parentTask.getTitle();

        String[] parts = source.split(",|\\s+and\\s+");
        List<TaskRequest> subtasks = new ArrayList<>();
        String due = parentTask.getDueDate() != null ? parentTask.getDueDate().toString() : null;
        for (String part : parts) {
            String clean = part.trim();
            if (!clean.isEmpty()) {
                String title = Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
                subtasks.add(new TaskRequest(title, "Subtask for: " + parentTask.getTitle(),
                        "false", due, parentTask.getPriority().name()));
            }
        }
        return subtasks;
	}
}
