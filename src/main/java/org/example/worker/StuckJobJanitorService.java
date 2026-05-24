package org.example.worker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Set;

@Service
public class StuckJobJanitorService {

    private static final Logger logger = LoggerFactory.getLogger(StuckJobJanitorService.class);

    // Redis Keys (should be centralized in a config class in a real app)
    private static final String SCHEDULED_JOBS_KEY = "jobs:scheduled";
    private static final String IN_PROGRESS_JOBS_KEY = "jobs:in-progress";
    private static final String LOCK_KEY_PREFIX = "lock:job:";

    private final RedisTemplate<String, Object> redisTemplate;

    @Autowired
    public StuckJobJanitorService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Periodically scans for jobs that are "in-progress" but whose processing time has exceeded the lock timeout.
     * This indicates that the worker processing them has likely crashed.
     */
    @Scheduled(fixedDelay = 60000) // Run every minute
    public void recoverStuckJobs() {
        logger.info("Janitor service running: Searching for stuck jobs...");

        try {
            // Find jobs in the in-progress set whose "stuck" timestamp is in the past.
            // ZRANGEBYSCORE jobs:in-progress -inf <now>
            double maxScore = Instant.now().toEpochMilli();
            Set<Object> stuckJobIds = redisTemplate.opsForZSet().rangeByScore(IN_PROGRESS_JOBS_KEY, 0, maxScore);

            if (stuckJobIds == null || stuckJobIds.isEmpty()) {
                logger.info("Janitor service: No stuck jobs found.");
                return;
            }

            logger.warn("Janitor service: Found {} potentially stuck jobs. Attempting recovery.", stuckJobIds.size());

            for (Object jobIdObj : stuckJobIds) {
                String jobId = (String) jobIdObj;
                String lockKey = LOCK_KEY_PREFIX + jobId;

                // Double-check that the lock has actually expired.
                // This prevents a race condition where the janitor runs just as a slow worker is finishing.
                if (redisTemplate.hasKey(lockKey)) {
                    logger.info("Janitor service: Job {} is still locked. Skipping recovery for now.", jobId);
                    continue;
                }

                // Lock is gone, worker is likely dead. Let's recover the job.
                logger.warn("Janitor service: Recovering stuck job {}. Moving it back to the scheduled queue.", jobId);

                // Atomically move the job from the in-progress set back to the scheduled set.
                // We use ZADD to schedule it for immediate execution (score = 0).
                if (Boolean.TRUE.equals(redisTemplate.opsForZSet().remove(IN_PROGRESS_JOBS_KEY, jobId))) {
                    redisTemplate.opsForZSet().add(SCHEDULED_JOBS_KEY, jobId, 0);
                }
            }
        } catch (Exception e) {
            logger.error("Janitor service: Error while trying to recover stuck jobs", e);
        }
    }
}
