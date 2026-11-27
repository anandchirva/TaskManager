package com.org.taskmanager.ai;

public class FakeLlmClient implements LlmClient{
	private int callCount = 0;

    @Override
    public String complete(String prompt) {
        callCount++;
        if (prompt != null && prompt.contains("Break down this task")) {
            return "Draft outline|Create initial structure\nReview draft|Check formatting and accuracy";
        }
        return "{\"title\":\"Pay rent\",\"description\":\"Monthly rent payment\",\"dueDate\":\"2026-12-01\",\"recurrence\":\"MONTHLY\"}";
    }

    public int getCallCount() {
        return callCount;
    }

    public void resetCallCount() {
        callCount = 0;
    }
}
