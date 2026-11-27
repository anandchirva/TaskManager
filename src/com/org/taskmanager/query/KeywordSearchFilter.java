package com.org.taskmanager.query;

import com.org.taskmanager.model.Task;

public class KeywordSearchFilter implements TaskFilter{

	private final String keyword;

    public KeywordSearchFilter(String keyword) {
        this.keyword = keyword == null ? "" : keyword.toLowerCase();
    }
	@Override
	public boolean matches(Task task) {
		// TODO Auto-generated method stub
		if (keyword.isEmpty()) return true;
        String title = task.getTitle() != null ? task.getTitle().toLowerCase() : "";
        String desc = task.getDescription() != null ? task.getDescription().toLowerCase() : "";
        return title.contains(keyword) || desc.contains(keyword);
	}
}
