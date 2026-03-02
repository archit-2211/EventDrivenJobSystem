package com.portfolio.jobs.worker.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.portfolio.jobs.common.event.JobStatus;
import com.portfolio.jobs.worker.exception.JobProcessingException;
import com.portfolio.jobs.worker.repository.JobRepository;

@Service
public class JobStatusService {
    private final JobRepository jobRepository;
    private final StatusCacheService statusCacheService;

    public JobStatusService(JobRepository jobRepository, StatusCacheService statusCacheService) {
        this.jobRepository = jobRepository;
        this.statusCacheService = statusCacheService;
    }

    @Transactional
    public void updateJobStatus(UUID jobId, JobStatus status) {
        jobRepository.findById(jobId)
                .ifPresentOrElse(job -> {
                            job.setStatus(status);
                            statusCacheService.putStatus(jobId, status);
                        },
                        () -> {
                            throw new JobProcessingException("Job not found for status update: " + jobId);
                        });
    }
}
