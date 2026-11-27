package com.org.taskmanager.query;

import java.util.List;

public final class TaskQuery {
	private final List<TaskFilter> filters;
    private final SortStrategy sortStrategy;
    private final int page;
    private final int size;

    TaskQuery(TaskQueryBuilder builder) {
        this.filters = List.copyOf(builder.getFilters());
        this.sortStrategy = builder.getSortStrategy();
        this.page = builder.getPage();
        this.size = builder.getSize();
    }

    public List<TaskFilter> getFilters() { return filters; }
    public SortStrategy getSortStrategy() { return sortStrategy; }
    public int getPage() { return page; }
    public int getSize() { return size; }
}
