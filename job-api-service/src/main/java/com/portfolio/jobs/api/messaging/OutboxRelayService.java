package com.portfolio.jobs.api.messaging;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.portfolio.jobs.api.model.OutboxEventEntity;
import com.portfolio.jobs.api.model.OutboxStatus;
import com.portfolio.jobs.api.repository.JobRepository;
import com.portfolio.jobs.api.repository.OutboxRepository;
import com.portfolio.jobs.api.service.StatusCacheService;
import com.portfolio.jobs.common.event.JobStatus;
import com.portfolio.jobs.common.tracing.CorrelationHeaders;

@Service
public class OutboxRelayService {
    private static final Logger logger = LoggerFactory.getLogger(OutboxRelayService.class);
    private static final int BATCH_SIZE = 100;

    private final OutboxRepository outboxRepository;
    private final JobRepository jobRepository;
    private final StatusCacheService statusCacheService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxRelayService(
            OutboxRepository outboxRepository,
            JobRepository jobRepository,
            StatusCacheService statusCacheService,
            KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.outboxRepository = outboxRepository;
        this.jobRepository = jobRepository;
        this.statusCacheService = statusCacheService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${app.outbox.fixed-delay-ms:1000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEventEntity> batch = outboxRepository.lockNextBatch(BATCH_SIZE);
        for (OutboxEventEntity event : batch) {
            try {
                kafkaTemplate.send(MessageBuilder.withPayload(event.getPayload())
                        .setHeader(KafkaHeaders.TOPIC, event.getTopic())
                        .setHeader(KafkaHeaders.KEY, event.getPartitionKey())
                        .setHeader(CorrelationHeaders.CORRELATION_ID, event.getCorrelationId())
                        .build()).get();
                markPublished(event);
            } catch (Exception exception) {
                markFailed(event, exception);
            }
        }
    }

    private void markPublished(OutboxEventEntity outboxEvent) {
        outboxEvent.setStatus(OutboxStatus.PUBLISHED);
        outboxEvent.setPublishedAt(Instant.now());
        outboxEvent.setNextAttemptAt(null);

        UUID jobId = outboxEvent.getAggregateId();
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(JobStatus.QUEUED);
            statusCacheService.putStatus(jobId, JobStatus.QUEUED);
        });

        logger.info("Outbox event published eventId={} aggregateId={}", outboxEvent.getEventId(), jobId);
    }

    private void markFailed(OutboxEventEntity outboxEvent, Exception exception) {
        int retries = outboxEvent.getRetryCount() + 1;
        outboxEvent.setRetryCount(retries);
        outboxEvent.setStatus(OutboxStatus.FAILED);
        outboxEvent.setNextAttemptAt(Instant.now().plus(Duration.ofSeconds((long) Math.min(300, Math.pow(2, retries)))));
        logger.error(
                "Outbox publish failed eventId={} retryCount={} message={}",
                outboxEvent.getEventId(),
                retries,
                exception.getMessage());
    }
}
