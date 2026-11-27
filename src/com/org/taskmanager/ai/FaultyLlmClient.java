package com.org.taskmanager.ai;

public class FaultyLlmClient implements LlmClient{
	public enum Mode {
        EMPTY_TITLE,
        IMPOSSIBLE_DATE,
        MALFORMED_TEXT,
        THROW_EXCEPTION
    }

    private final Mode mode;

    public FaultyLlmClient(Mode mode) {
        this.mode = mode;
    }

    @Override
    public String complete(String prompt) throws Exception {
        return switch (mode) {
            case EMPTY_TITLE -> "{\"title\":\"\",\"description\":\"Missing title\",\"dueDate\":\"2026-12-01\"}";
            case IMPOSSIBLE_DATE -> "{\"title\":\"Bad date\",\"description\":\"Desc\",\"dueDate\":\"2026-02-30\"}";
            case MALFORMED_TEXT -> "Sorry, I cannot help with that.";
            case THROW_EXCEPTION -> throw new RuntimeException("Simulated network timeout");
        };
    }
}
