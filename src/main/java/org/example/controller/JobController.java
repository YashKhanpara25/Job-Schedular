package org.example.controller;

import org.example.dto.JobSubmissionRequest;
import org.example.service.JobService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    @Autowired
    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/submit")
    public ResponseEntity<UUID> submitJob(@RequestBody JobSubmissionRequest request) {
        UUID jobId = jobService.scheduleJob(request);
        return ResponseEntity.ok(jobId);
    }
}
