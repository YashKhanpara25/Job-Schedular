package org.example.worker.handler;

import org.example.model.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ExampleTaskHandler implements TaskHandler {

    private static final Logger logger = LoggerFactory.getLogger(ExampleTaskHandler.class);
    public static final String TASK_TYPE = "example";

    @Override
    public void execute(Job job) throws Exception {
        logger.info("Executing example task for job ID: {}", job.getId());
        logger.info("Payload: {}", job.getPayload());

        // Simulate some work
        Thread.sleep(5000); // 5 seconds

        logger.info("Example task completed for job ID: {}", job.getId());
    }

    @Override
    public String getTaskType() {
        return TASK_TYPE;
    }
}
