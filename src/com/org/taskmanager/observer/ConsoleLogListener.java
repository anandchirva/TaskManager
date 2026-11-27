package com.org.taskmanager.observer;

import com.org.taskmanager.model.Task;

public class ConsoleLogListener implements TaskEventListener{

	@Override
	public void onEvent(String eventType, Task task) {
		// TODO Auto-generated method stub
		System.out.println("[EVENT] " + eventType + " -> Task #" + task.getId() + ": " + task.getTitle());
	}
	
}
