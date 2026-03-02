package com.portfolio.jobs.api.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.portfolio.jobs.api.controller.JobStatusResponse;
import com.portfolio.jobs.api.exception.NotFoundException;
import com.portfolio.jobs.api.repository.JobRepository;
import com.portfolio.jobs.common.event.JobStatus;

@Service
public class JobQueryService {
    private final JobRepository jobRepository;
    private final StatusCacheService statusCacheService;

    public JobQueryService(JobRepository jobRepository, StatusCacheService statusCacheService) {
        this.jobRepository = jobRepository;
        this.statusCacheService = statusCacheService;
    }

    public JobStatusResponse getStatus(UUID jobId) {
        JobStatus status = statusCacheService.findStatus(jobId)
                .orElseGet(() -> jobRepository.findById(jobId)
                        .map(entity -> {
                            statusCacheService.putStatus(jobId, entity.getStatus());
                            return entity.getStatus();
                        })
                        .orElseThrow(() -> new NotFoundException("Job not found: " + jobId)));

        return new JobStatusResponse(jobId, status.name());
    }
}
