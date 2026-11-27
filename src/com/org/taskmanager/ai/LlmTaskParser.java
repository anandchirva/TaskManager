package com.org.taskmanager.ai;

import java.util.Map;

import com.org.taskmanager.exception.BadGatewayException;
import com.org.taskmanager.exception.ServiceUnavailableException;
import com.org.taskmanager.model.ParsedTask;

public class LlmTaskParser implements TaskParser{
	
	private final LlmClient client;
    private final String apiKey;
    
    public LlmTaskParser(LlmClient client, String apiKey) {
        this.client = client;
        this.apiKey = apiKey;
    }
    
	
	@Override
	public ParsedTask parse(String text, String today) {
		// TODO Auto-generated method stub
		 if (apiKey == null || apiKey.isBlank()) {
	            throw new ServiceUnavailableException("LLM_API_KEY environment variable is missing");
	        }

	        String prompt = "Today is " + today + ". Extract a task from: \"" + text + "\". " +
	                "Reply ONLY with valid JSON containing keys: " +
	                "\"title\" (string), \"description\" (string), " +
	                "\"dueDate\" (YYYY-MM-DD or empty string), \"recurrence\" (string or empty string).";

	        String rawReply;
	        try {
	            rawReply = client.complete(prompt); // Adjust method name if instructor's LlmClient differs
	        } catch (Exception e) {
	            throw new BadGatewayException("LLM service call failed: " + e.getMessage());
	        }
	        
	        if (rawReply == null || rawReply.isBlank()) {
	            throw new BadGatewayException("LLM returned an empty response");
	        }
	        
	        try {
	            Map<String, String> json = SimpleJson.parseObject(rawReply); // Instructor's SimpleJson helper
	            String title = json.get("title");
	            String description = json.getOrDefault("description", text);
	            String dueDate = json.get("dueDate");
	            String recurrence = json.get("recurrence");

	            return new ParsedTask(title, description, dueDate, recurrence);
	        } catch (Exception e) {
	            throw new BadGatewayException("Failed to parse LLM JSON output: " + e.getMessage());
	        }
		
	}

}
