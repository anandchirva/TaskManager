package com.org.taskmanager.observer;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import com.org.taskmanager.model.Task;

public class AuditTrailListener implements TaskEventListener{
	
	private final Map<String, Integer> eventCounts = new HashMap<>();

	@Override
	public void onEvent(String eventType, Task task) {
		// TODO Auto-generated method stub
		eventCounts.put(eventType, eventCounts.getOrDefault(eventType, 0) + 1);
	}
	
	public int getCount(String eventType) {
        return eventCounts.getOrDefault(eventType, 0);
    }

    public Map<String, Integer> getAllCounts() {
        return Collections.unmodifiableMap(eventCounts);
    }
	
}
