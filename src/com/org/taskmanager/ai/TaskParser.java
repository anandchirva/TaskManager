package com.org.taskmanager.ai;

import com.org.taskmanager.model.ParsedTask;

public interface TaskParser {
	ParsedTask parse(String text, String today);
}
