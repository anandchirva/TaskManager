package com.org.taskmanager.query;

import java.util.Comparator;

import com.org.taskmanager.model.Task;

public class SortByPriority implements SortStrategy{
	private final boolean ascending;

    public SortByPriority(boolean ascending) {
        this.ascending = ascending;
    }

    @Override
    public int compare(Task a, Task b) {
        Comparator<Task> cmp = Comparator.comparing(Task::getPriority);
        return ascending ? cmp.compare(a, b) : cmp.reversed().compare(a, b);
    }
}
