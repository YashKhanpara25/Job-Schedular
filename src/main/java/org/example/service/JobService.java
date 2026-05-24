package org.example.service;

import org.example.dto.JobSubmissionRequest;
import org.example.model.Job;
import org.example.model.JobStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class JobService {

    // Redis Key for the Hash containing all job details. HASH: "jobs:details", FIELD: "<jobId>", VALUE: "{jobObject}"
    private static final String JOB_DETAILS_KEY = "jobs:details";
    // Redis Key for the Sorted Set used for scheduling. ZSET: "jobs:scheduled", MEMBER: "<jobId>", SCORE: "<executionTimestamp>"
    private static final String SCHEDULED_JOBS_KEY = "jobs:scheduled";

    private final RedisTemplate<String, Object> redisTemplate;

    @Autowired
    public JobService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Submits a new job, storing its details in a Redis Hash and scheduling it in a Sorted Set.
     * This is the correct, decoupled way to handle job storage and scheduling.
     *
     * @param request The job submission request.
     * @return The UUID of the newly created job.
     */
    public UUID scheduleJob(JobSubmissionRequest request) {
        LocalDateTime scheduledAt = request.getScheduledAt() != null ? request.getScheduledAt() : LocalDateTime.now();

        Job newJob = new Job(
                request.getTaskType(),
                request.getPayload(),
                scheduledAt,
                request.getMaxRetries()
        );
        newJob.setStatus(JobStatus.PENDING);

        // 1. Store the full job details in a Redis Hash.
        // This allows for efficient updates (e.g., incrementing retry count) without touching the scheduling set.
        // Command: HSET jobs:details <jobId> <serializedJobObject>
        redisTemplate.opsForHash().put(JOB_DETAILS_KEY, newJob.getId().toString(), newJob);

        // 2. Add the job's ID to the Sorted Set for scheduling.
        // The score is the execution timestamp, allowing Redis to keep the set sorted by time.
        // The member is just the ID, keeping the sorted set lightweight.
        // Command: ZADD jobs:scheduled <timestamp> <jobId>
        double score = scheduledAt.toInstant(ZoneOffset.UTC).toEpochMilli();
        redisTemplate.opsForZSet().add(SCHEDULED_JOBS_KEY, newJob.getId().toString(), score);

        return newJob.getId();
    }
}
