# Failure Handling

## Failure Scenarios and Mitigations

### 1. API Writes Job But Kafka Is Unavailable

Risk:
- Job accepted but no event published.

Mitigation:
- Outbox event persists in same transaction as job row.
- Relay retries publish with exponential scheduling (`next_attempt_at`).

Outcome:
- Event is eventually published once Kafka recovers.

### 2. Worker Processing Fails Transiently

Risk:
- Temporary dependency outage causes repeated job failures.

Mitigation:
- Resilience4j retry + circuit breaker.
- Kafka consumer retry via `DefaultErrorHandler` with exponential backoff.

Outcome:
- Job can recover without manual intervention.

### 3. Worker Processing Fails Permanently

Risk:
- Poison messages block throughput.

Mitigation:
- Non-retryable exceptions are sent immediately to DLQ.
- Retry-exhausted messages routed to DLQ.
- DLT listener marks job `FAILED`.

Outcome:
- Main consumer flow remains healthy.

### 4. Duplicate Message Delivery

Risk:
- At-least-once delivery may execute same job multiple times.

Mitigation:
- `processed_events` dedup ledger with unique event key.

Outcome:
- Duplicate records are ignored safely.

### 5. Redis Unavailable

Risk:
- Status lookups lose low-latency cache.

Mitigation:
- Fallback to PostgreSQL in API service.
- Cache is rebuilt opportunistically.

Outcome:
- Correctness preserved; latency increases.

### 6. Partial Regional/Node Outage

Risk:
- One worker instance fails.

Mitigation:
- Consumer group rebalance shifts partitions to surviving workers.

Outcome:
- Service continues with reduced capacity.

## Operational Runbook Guidance

- Alert on DLQ growth rate and outbox backlog age.
- Track `FAILED` status rates by `jobType`.
- Implement replay tooling for DLQ after bugfix deployment.
- Establish max accepted outbox lag SLO (example: < 30 seconds p95).
