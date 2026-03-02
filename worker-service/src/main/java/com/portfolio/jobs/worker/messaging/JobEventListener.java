package com.portfolio.jobs.worker.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.jobs.common.event.EventTopics;
import com.portfolio.jobs.common.event.JobRequestedEvent;
import com.portfolio.jobs.common.event.JobStatus;
import com.portfolio.jobs.common.tracing.CorrelationHeaders;
import com.portfolio.jobs.common.tracing.CorrelationIdHolder;
import com.portfolio.jobs.worker.service.JobProcessingOrchestrator;
import com.portfolio.jobs.worker.service.JobStatusService;

@Component
public class JobEventListener {
    private static final Logger logger = LoggerFactory.getLogger(JobEventListener.class);

    private final ObjectMapper objectMapper;
    private final JobProcessingOrchestrator orchestrator;
    private final JobStatusService jobStatusService;

    public JobEventListener(
            ObjectMapper objectMapper,
            JobProcessingOrchestrator orchestrator,
            JobStatusService jobStatusService
    ) {
        this.objectMapper = objectMapper;
        this.orchestrator = orchestrator;
        this.jobStatusService = jobStatusService;
    }

    @KafkaListener(
            topics = EventTopics.JOB_REQUESTED_V1,
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onJobRequested(
            ConsumerRecord<String, String> record,
            @Header(value = CorrelationHeaders.CORRELATION_ID, required = false) String correlationId
    ) throws Exception {
        CorrelationIdHolder.set(correlationId == null ? "missing-correlation-id" : correlationId);
        try {
            JobRequestedEvent event = objectMapper.readValue(record.value(), JobRequestedEvent.class);
            logger.info("Received job event eventId={} jobId={} partition={} offset={}",
                    event.eventId(), event.jobId(), record.partition(), record.offset());
            orchestrator.process(event);
        } finally {
            CorrelationIdHolder.clear();
        }
    }

    @KafkaListener(
            topics = EventTopics.JOB_REQUESTED_V1_DLT,
            groupId = "${spring.kafka.consumer.group-id}.dlt",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onDeadLetterEvent(
            @Payload String payload,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key
    ) {
        try {
            JobRequestedEvent event = objectMapper.readValue(payload, JobRequestedEvent.class);
            logger.error("DLQ consumed for jobId={} eventId={} key={}", event.jobId(), event.eventId(), key);
            jobStatusService.updateJobStatus(event.jobId(), JobStatus.FAILED);
        } catch (Exception exception) {
            logger.error("Failed processing DLT payload for key={} message={}", key, exception.getMessage());
        }
    }
}
