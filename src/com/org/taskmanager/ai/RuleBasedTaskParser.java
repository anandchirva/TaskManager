package com.org.taskmanager.ai;

import java.time.LocalDate;

import com.org.taskmanager.model.ParsedTask;

public class RuleBasedTaskParser implements TaskParser{

	@Override
	public ParsedTask parse(String text, String today) {
		// TODO Auto-generated method stub
		String lower = text.toLowerCase();
        LocalDate baseDate = LocalDate.parse(today);

        String dueDate = null;
        if (lower.contains("tomorrow")) {
            dueDate = baseDate.plusDays(1).toString();
        } else if (lower.contains("1st")) {
            LocalDate nextFirst = baseDate.withDayOfMonth(1);
            if (!nextFirst.isAfter(baseDate)) {
                nextFirst = nextFirst.plusMonths(1);
            }
            dueDate = nextFirst.toString();
        }
        String recurrence = null;
        if (lower.contains("every month")) {
            recurrence = "MONTHLY";
        } else if (lower.contains("every week")) {
            recurrence = "WEEKLY";
        }

        String title = text.trim();
        if (title.toLowerCase().startsWith("remind me to ")) {
            title = title.substring("remind me to ".length()).trim();
        }
        if (!title.isEmpty()) {
            title = Character.toUpperCase(title.charAt(0)) + title.substring(1);
        }

        return new ParsedTask(title, text.trim(), dueDate, recurrence);
	}
	
	
}
