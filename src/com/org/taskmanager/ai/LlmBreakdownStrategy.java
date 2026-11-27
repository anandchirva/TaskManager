package com.org.taskmanager.ai;

import java.util.ArrayList;
import java.util.List;

import com.org.taskmanager.exception.BadGatewayException;
import com.org.taskmanager.exception.ServiceUnavailableException;
import com.org.taskmanager.model.Task;
import com.org.taskmanager.model.TaskRequest;

public class LlmBreakdownStrategy implements BreakdownStrategy{
	
	private final LlmClient client;
    private final String apiKey;

    public LlmBreakdownStrategy(LlmClient client, String apiKey) {
        this.client = client;
        this.apiKey = apiKey;
    }
    
	@Override
	public List<TaskRequest> breakDown(Task parentTask) {
		// TODO Auto-generated method stub
		if (apiKey == null || apiKey.isBlank()) {
            throw new ServiceUnavailableException("LLM_API_KEY environment variable is missing");
        }

        String prompt = "Break down this task into 2 to 5 actionable subtasks.\n" +
                "Title: " + parentTask.getTitle() + "\n" +
                "Description: " + parentTask.getDescription() + "\n" +
                "Reply with ONLY one subtask per line in the exact format: title|description";

        String reply;
        try {
            reply = client.complete(prompt);
        } catch (Exception e) {
            throw new BadGatewayException("LLM breakdown call failed: " + e.getMessage());
        }
        if (reply == null || reply.isBlank()) {
            throw new BadGatewayException("LLM returned empty breakdown");
        }
        
        List<TaskRequest> subtasks = new ArrayList<>();
        String[] lines = reply.split("\\r?\\n");
        for (String line : lines) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|", 2);
            if (parts.length < 2) {
                throw new BadGatewayException("Malformed subtask line from LLM: " + line);
            }
            String subTitle = parts[0].trim();
            String subDesc = parts[1].trim();
            String due = parentTask.getDueDate() != null ? parentTask.getDueDate().toString() : null;
            subtasks.add(new TaskRequest(subTitle, subDesc, "false", due, parentTask.getPriority().name()));
        }
        if (subtasks.isEmpty()) {
            throw new BadGatewayException("LLM produced zero valid subtasks");
        }
        return subtasks;
	}

	
}
