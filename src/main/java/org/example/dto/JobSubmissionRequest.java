package org.example.dto;

import java.time.LocalDateTime;

public class JobSubmissionRequest {
    private String taskType;
    private String payload;
    private LocalDateTime scheduledAt; // Optional, if not provided, schedule immediately
    private int maxRetries;

    // Constructors
    public JobSubmissionRequest() {
    }

    public JobSubmissionRequest(String taskType, String payload, LocalDateTime scheduledAt, int maxRetries) {
        this.taskType = taskType;
        this.payload = payload;
        this.scheduledAt = scheduledAt;
        this.maxRetries = maxRetries;
    }

    // Getters and Setters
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

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }
}
