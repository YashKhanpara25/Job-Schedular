package org.example.worker;

import org.example.model.Job;
import org.example.model.JobStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.concurrent.ExecutorService;

@Service
public class JobPollingService {

    private static final Logger logger = LoggerFactory.getLogger(JobPollingService.class);

    // --- Redis Keys ---
    private static final String JOB_DETAILS_KEY = "jobs:details";
    private static final String SCHEDULED_JOBS_KEY = "jobs:scheduled";
    private static final String IN_PROGRESS_JOBS_KEY = "jobs:in-progress";
    private static final String DEAD_LETTER_KEY = "jobs:dead";
    private static final String LOCK_KEY_PREFIX = "lock:job:";

    // --- Configuration ---
    private static final Duration LOCK_TIMEOUT = Duration.ofMinutes(5);
    private static final long BASE_RETRY_DELAY_SECONDS = 60;

    private final RedisTemplate<String, Object> redisTemplate;
    private final JobExecutionService jobExecutionService;
    private final ExecutorService jobExecutor;

    @Autowired
    public JobPollingService(RedisTemplate<String, Object> redisTemplate,
                             JobExecutionService jobExecutionService,
                             @Qualifier("jobExecutor") ExecutorService jobExecutor) {
        this.redisTemplate = redisTemplate;
        this.jobExecutionService = jobExecutionService;
        this.jobExecutor = jobExecutor;
    }

    @Scheduled(fixedDelay = 5000) // Poll every 5 seconds
    public void pollForJobs() {
        logger.info("Polling for available jobs...");

        // This loop allows a single worker to drain the queue of all due jobs during its polling cycle.
        // It combines the safety of atomic ZPOPMIN with high throughput.
        while (true) {
            Set<ZSetOperations.TypedTuple<Object>> tuples = redisTemplate.opsForZSet().popMin(SCHEDULED_JOBS_KEY, 1);

            if (tuples == null || tuples.isEmpty()) {
                // No more jobs in the queue, exit the loop for this polling cycle.
                break;
            }

            ZSetOperations.TypedTuple<Object> tuple = tuples.iterator().next();
            String jobId = (String) tuple.getValue();
            Double score = tuple.getScore();

            if (jobId == null || score == null) continue;

            // Check if the job is actually ready to be processed.
            if (score > Instant.now().toEpochMilli()) {
                // It's not time yet, put it back and stop polling for this cycle.
                // The jobs are sorted, so any subsequent job will also be in the future.
                redisTemplate.opsForZSet().add(SCHEDULED_JOBS_KEY, jobId, score);
                break;
            }

            logger.info("Found due job {}. Attempting to process.", jobId);
            // Move the job to the in-progress set and submit for execution.
            double stuckTimestamp = Instant.now().plus(LOCK_TIMEOUT).toEpochMilli();
            redisTemplate.opsForZSet().add(IN_PROGRESS_JOBS_KEY, jobId, stuckTimestamp);

            jobExecutor.submit(() -> processJob(jobId));
        }
    }

    private void processJob(String jobId) {
        String lockKey = LOCK_KEY_PREFIX + jobId;
        if (Boolean.FALSE.equals(redisTemplate.opsForValue().setIfAbsent(lockKey, "processing", LOCK_TIMEOUT))) {
            logger.warn("Could not acquire lock for job {}, it might be already processing or stuck.", jobId);
            return;
        }

        try {
            Job job = (Job) redisTemplate.opsForHash().get(JOB_DETAILS_KEY, jobId);
            if (job == null) {
                logger.error("CRITICAL: Job details not found for job ID: {}. Removing from in-progress.", jobId);
                redisTemplate.opsForZSet().remove(IN_PROGRESS_JOBS_KEY, jobId);
                return;
            }

            job.setStatus(JobStatus.RUNNING);
            redisTemplate.opsForHash().put(JOB_DETAILS_KEY, jobId, job);
            jobExecutionService.executeJob(job);

            logger.info("Job {} executed successfully.", jobId);
            job.setStatus(JobStatus.COMPLETED);
            redisTemplate.opsForHash().put(JOB_DETAILS_KEY, jobId, job);
            redisTemplate.opsForZSet().remove(IN_PROGRESS_JOBS_KEY, jobId);

        } catch (Exception e) {
            logger.error("Job {} failed with exception: {}", jobId, e.getMessage());
            handleFailure(jobId);
        } finally {
            redisTemplate.delete(lockKey);
            logger.info("Lock released for job {}.", jobId);
        }
    }

    private void handleFailure(String jobId) {
        Job job = (Job) redisTemplate.opsForHash().get(JOB_DETAILS_KEY, jobId);
        if (job == null) return;

        int currentRetries = job.getRetries() + 1;
        job.setRetries(currentRetries);

        if (currentRetries >= job.getMaxRetries()) {
            logger.warn("Job {} has reached max retries ({}). Moving to dead-letter queue.", jobId, job.getMaxRetries());
            job.setStatus(JobStatus.DEAD);
            redisTemplate.opsForHash().put(JOB_DETAILS_KEY, jobId, job);
            redisTemplate.opsForList().leftPush(DEAD_LETTER_KEY, job);
        } else {
            long delaySeconds = (long) (BASE_RETRY_DELAY_SECONDS * Math.pow(2, currentRetries - 1));
            LocalDateTime nextExecutionTime = LocalDateTime.now().plusSeconds(delaySeconds);
            double score = nextExecutionTime.toInstant(ZoneOffset.UTC).toEpochMilli();

            logger.info("Retrying job {} (attempt {}). Next execution in {} seconds.", jobId, currentRetries, delaySeconds);
            job.setStatus(JobStatus.PENDING);
            job.setScheduledAt(nextExecutionTime);
            redisTemplate.opsForHash().put(JOB_DETAILS_KEY, jobId, job);
            redisTemplate.opsForZSet().add(SCHEDULED_JOBS_KEY, jobId, score);
        }

        redisTemplate.opsForZSet().remove(IN_PROGRESS_JOBS_KEY, jobId);
    }
}
