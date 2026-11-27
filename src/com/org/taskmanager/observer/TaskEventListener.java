package com.org.taskmanager.observer;

import com.org.taskmanager.model.Task;

public interface TaskEventListener {
    void onEvent(String eventType, Task task);
}
