package com.portfolio.jobs.api.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.portfolio.jobs.api.service.JobCommandService;
import com.portfolio.jobs.api.service.JobQueryService;
import com.portfolio.jobs.common.tracing.CorrelationHeaders;
import com.portfolio.jobs.common.tracing.CorrelationIdHolder;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/jobs")
@Validated
public class JobController {
    private final JobCommandService jobCommandService;
    private final JobQueryService jobQueryService;

    public JobController(JobCommandService jobCommandService, JobQueryService jobQueryService) {
        this.jobCommandService = jobCommandService;
        this.jobQueryService = jobQueryService;
    }

    @PostMapping
    public ResponseEntity<CreateJobResponse> createJob(
            @Valid @RequestBody CreateJobRequest request,
            @RequestHeader(value = CorrelationHeaders.CORRELATION_ID, required = false) String correlationId
    ) {
        String effectiveCorrelationId = correlationId == null || correlationId.isBlank()
                ? CorrelationIdHolder.getOrCreate()
                : correlationId;

        UUID jobId = jobCommandService.createJob(request, effectiveCorrelationId);

        return ResponseEntity.created(URI.create("/api/v1/jobs/" + jobId))
                .body(new CreateJobResponse(jobId, "ACCEPTED"));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobStatusResponse> getJobStatus(@PathVariable UUID jobId) {
        return ResponseEntity.ok(jobQueryService.getStatus(jobId));
    }
}
