package com.portfolio.jobs.common.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record JobRequestedEvent(
        UUID eventId,
        UUID jobId,
        String jobType,
        Map<String, Object> payload,
        String correlationId,
        Instant createdAt
) {
}
