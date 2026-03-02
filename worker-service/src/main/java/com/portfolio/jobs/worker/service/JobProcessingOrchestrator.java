package com.portfolio.jobs.worker.service;

import java.util.UUID;
import java.util.concurrent.CompletionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.portfolio.jobs.common.event.JobRequestedEvent;
import com.portfolio.jobs.common.event.JobStatus;
import com.portfolio.jobs.worker.exception.NonRetryableJobException;
import com.portfolio.jobs.worker.exception.RetryableJobException;
import com.portfolio.jobs.worker.model.ProcessedEventEntity;
import com.portfolio.jobs.worker.repository.ProcessedEventRepository;

@Service
public class JobProcessingOrchestrator {
    private static final Logger logger = LoggerFactory.getLogger(JobProcessingOrchestrator.class);

    private final ProcessedEventRepository processedEventRepository;
    private final WorkerExecutionService workerExecutionService;
    private final JobStatusService jobStatusService;
    private final String consumerGroup;

    public JobProcessingOrchestrator(
            ProcessedEventRepository processedEventRepository,
            WorkerExecutionService workerExecutionService,
            JobStatusService jobStatusService,
            @Value("${spring.kafka.consumer.group-id}") String consumerGroup
    ) {
        this.processedEventRepository = processedEventRepository;
        this.workerExecutionService = workerExecutionService;
        this.jobStatusService = jobStatusService;
        this.consumerGroup = consumerGroup;
    }

    @Transactional
    public void process(JobRequestedEvent event) {
        if (processedEventRepository.existsById(event.eventId())) {
            logger.info("Skipping duplicate event eventId={} jobId={}", event.eventId(), event.jobId());
            return;
        }

        jobStatusService.updateJobStatus(event.jobId(), JobStatus.IN_PROGRESS);

        try {
            workerExecutionService.execute(event).join();
            jobStatusService.updateJobStatus(event.jobId(), JobStatus.COMPLETED);
            markProcessed(event.eventId());
        } catch (CompletionException completionException) {
            Throwable cause = completionException.getCause();
            if (cause instanceof NonRetryableJobException nonRetryableJobException) {
                throw nonRetryableJobException;
            }
            if (cause instanceof RetryableJobException retryableJobException) {
                throw retryableJobException;
            }
            throw new RetryableJobException("Unexpected failure during execution", cause);
        }
    }

    private void markProcessed(UUID eventId) {
        ProcessedEventEntity processed = new ProcessedEventEntity();
        processed.setEventId(eventId);
        processed.setConsumerGroup(consumerGroup);
        try {
            processedEventRepository.save(processed);
        } catch (DataIntegrityViolationException ignored) {
            logger.info("Detected duplicate processed record for eventId={}", eventId);
        }
    }
}
