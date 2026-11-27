package com.org.taskmanager.ai;

public class ParserFactory {
	private ParserFactory() {}

    public static TaskParser createParser(LlmClient client) {
        String apiKey = System.getenv("LLM_API_KEY");
        if (apiKey != null && !apiKey.isBlank() && client != null) {
            return new LlmTaskParser(client, apiKey);
        }
        return new RuleBasedTaskParser();
    }
    
    public static BreakdownStrategy createBreakdownStrategy(LlmClient client) {
        String apiKey = System.getenv("LLM_API_KEY");
        if (apiKey != null && !apiKey.isBlank() && client != null) {
            return new LlmBreakdownStrategy(client, apiKey);
        }
        return new RuleBasedBreakdownStrategy();
    }
}
