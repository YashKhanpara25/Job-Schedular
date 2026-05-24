package org.example.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "jobs")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(nullable = false)
    private String taskType;

    @Lob // For larger text payloads
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    private int retryCount;

    @Column(nullable = false)
    private int maxRetries;

    @Lob // For potentially larger error messages
    private String errorMessage;

    // Constructors
    public Job() {
        this.createdAt = LocalDateTime.now();
        this.status = JobStatus.PENDING;
        this.retryCount = 0;
    }

    public Job(String taskType, String payload, LocalDateTime scheduledAt, int maxRetries) {
        this();
        this.taskType = taskType;
        this.payload = payload;
        this.scheduledAt = scheduledAt;
        this.maxRetries = maxRetries;
    }

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    @Override
    public String toString() {
        return "Job{" +
               "id=" + id +
               ", taskType='" + taskType + '\'' +
               ", status=" + status +
               ", createdAt=" + createdAt +
               ", scheduledAt=" + scheduledAt +
               ", retryCount=" + retryCount +
               ", maxRetries=" + maxRetries +
               '}';
    }
}
