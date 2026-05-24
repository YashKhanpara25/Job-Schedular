package org.example.worker;

import org.example.model.Job;
import org.example.model.JobStatus;
import org.example.repository.JobRepository;
import org.example.worker.handler.TaskHandler;
import org.example.worker.handler.TaskHandlerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class JobExecutionService {

    private static final Logger logger = LoggerFactory.getLogger(JobExecutionService.class);
    private static final long INITIAL_RETRY_DELAY_SECONDS = 60; // 1 minute

    private final JobRepository jobRepository;
    private final TaskHandlerFactory taskHandlerFactory;

    @Autowired
    public JobExecutionService(JobRepository jobRepository, TaskHandlerFactory taskHandlerFactory) {
        this.jobRepository = jobRepository;
        this.taskHandlerFactory = taskHandlerFactory;
    }

    @Transactional
    public void executeJob(Job job) {
        try {
            logger.info("Starting execution of job ID: {}", job.getId());
            job.setStatus(JobStatus.RUNNING);
            jobRepository.save(job);

            TaskHandler handler = taskHandlerFactory.getHandler(job.getTaskType());
            handler.execute(job);

            job.setStatus(JobStatus.COMPLETED);
            jobRepository.save(job);
            logger.info("Successfully completed job ID: {}", job.getId());
        } catch (Exception e) {
            logger.error("Failed to execute job ID: {}. Preparing for retry or failure.", job.getId(), e);
            handleFailure(job, e);
        }
    }

    private void handleFailure(Job job, Exception e) {
        int retryCount = job.getRetryCount();
        if (retryCount < job.getMaxRetries()) {
            job.setRetryCount(retryCount + 1);
            long delaySeconds = (long) (INITIAL_RETRY_DELAY_SECONDS * Math.pow(2, retryCount));
            job.setScheduledAt(LocalDateTime.now().plusSeconds(delaySeconds));
            job.setStatus(JobStatus.PENDING); // Reschedule
            job.setErrorMessage(e.getMessage());
            logger.warn("Retrying job ID: {}. Retry count: {}. Rescheduled to: {}", job.getId(), job.getRetryCount(), job.getScheduledAt());
        } else {
            job.setStatus(JobStatus.FAILED);
            job.setErrorMessage(e.getMessage());
            logger.error("Job ID: {} has failed after {} retries.", job.getId(), job.getMaxRetries());
        }
        jobRepository.save(job);
    }
}
