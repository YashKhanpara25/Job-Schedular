package org.example.worker.handler;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Component
public class TaskHandlerFactory {

    private final Map<String, TaskHandler> handlers = new HashMap<>();

    @Autowired
    public TaskHandlerFactory(Set<TaskHandler> handlerSet) {
        for (TaskHandler handler : handlerSet) {
            handlers.put(handler.getTaskType(), handler);
        }
    }

    public TaskHandler getHandler(String taskType) {
        TaskHandler handler = handlers.get(taskType);
        if (handler == null) {
            throw new IllegalArgumentException("No handler found for task type: " + taskType);
        }
        return handler;
    }
}
