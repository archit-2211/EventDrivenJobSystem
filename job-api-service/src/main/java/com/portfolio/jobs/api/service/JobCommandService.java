package com.portfolio.jobs.api.service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.jobs.api.controller.CreateJobRequest;
import com.portfolio.jobs.api.model.JobEntity;
import com.portfolio.jobs.api.model.OutboxEventEntity;
import com.portfolio.jobs.api.model.OutboxStatus;
import com.portfolio.jobs.api.repository.JobRepository;
import com.portfolio.jobs.api.repository.OutboxRepository;
import com.portfolio.jobs.common.event.EventTopics;
import com.portfolio.jobs.common.event.JobRequestedEvent;
import com.portfolio.jobs.common.event.JobStatus;

@Service
public class JobCommandService {
    private final JobRepository jobRepository;
    private final OutboxRepository outboxRepository;
    private final StatusCacheService statusCacheService;
    private final ObjectMapper objectMapper;

    public JobCommandService(
            JobRepository jobRepository,
            OutboxRepository outboxRepository,
            StatusCacheService statusCacheService,
            ObjectMapper objectMapper
    ) {
        this.jobRepository = jobRepository;
        this.outboxRepository = outboxRepository;
        this.statusCacheService = statusCacheService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public UUID createJob(CreateJobRequest request, String correlationId) {
        UUID jobId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        JobEntity entity = new JobEntity();
        entity.setId(jobId);
        entity.setJobType(request.jobType());
        entity.setPayload(writeJson(request.payload()));
        entity.setStatus(JobStatus.ACCEPTED);
        entity.setCorrelationId(correlationId);
        jobRepository.save(entity);

        JobRequestedEvent event = new JobRequestedEvent(
                eventId,
                jobId,
                request.jobType(),
                request.payload(),
                correlationId,
                Instant.now()
        );

        OutboxEventEntity outbox = new OutboxEventEntity();
        outbox.setEventId(event.eventId());
        outbox.setAggregateId(jobId);
        outbox.setAggregateType("JOB");
        outbox.setEventType("JobRequested");
        outbox.setTopic(EventTopics.JOB_REQUESTED_V1);
        outbox.setPartitionKey(jobId.toString());
        outbox.setCorrelationId(correlationId);
        outbox.setPayload(writeJson(event));
        outbox.setStatus(OutboxStatus.NEW);
        outbox.setRetryCount(0);
        outboxRepository.save(outbox);

        statusCacheService.putStatus(jobId, JobStatus.ACCEPTED);
        return jobId;
    }

    private String writeJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize object", exception);
        }
    }
}
