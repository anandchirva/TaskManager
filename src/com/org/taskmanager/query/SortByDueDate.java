package com.org.taskmanager.query;

import java.util.Comparator;

import com.org.taskmanager.model.Task;

public class SortByDueDate implements SortStrategy{
	
	private final boolean ascending;

    public SortByDueDate(boolean ascending) {
        this.ascending = ascending;
    }

    @Override
    public int compare(Task a, Task b) {
        Comparator<Task> cmp = Comparator.comparing(
            Task::getDueDate,
            Comparator.nullsLast(Comparator.naturalOrder())
        );
        return ascending ? cmp.compare(a, b) : cmp.reversed().compare(a, b);
    }
}
