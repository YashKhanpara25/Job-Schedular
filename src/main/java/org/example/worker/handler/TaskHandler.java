package org.example.worker.handler;

import org.example.model.Job;

public interface TaskHandler {
    /**
     * Executes the logic for a given job.
     * @param job The job to be processed.
     * @throws Exception if the job fails to execute.
     */
    void execute(Job job) throws Exception;

    /**
     * Returns the unique task type that this handler is responsible for.
     * @return The task type identifier.
     */
    String getTaskType();
}
