package com.org.taskmanager.query;

import java.util.ArrayList;
import java.util.List;

public class TaskQueryBuilder {
	private final List<TaskFilter> filters = new ArrayList<>();
    private SortStrategy sortStrategy = null;
    private int page = 1;
    private int size = 10;

    public TaskQueryBuilder addFilter(TaskFilter filter) {
        if (filter != null) {
            this.filters.add(filter);
        }
        return this;
    }
    
    public TaskQueryBuilder sortBy(SortStrategy sortStrategy) {
        this.sortStrategy = sortStrategy;
        return this;
    }

    public TaskQueryBuilder page(int page) {
        this.page = page;
        return this;
    }

    public TaskQueryBuilder size(int size) {
        this.size = size;
        return this;
    }
    
    public TaskQuery build() {
        return new TaskQuery(this);
    }

    List<TaskFilter> getFilters() { return filters; }
    SortStrategy getSortStrategy() { return sortStrategy; }
    int getPage() { return page; }
    int getSize() { return size; }
}
