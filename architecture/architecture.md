# Architecture

## System Topology

flowchart LR
  Client[Client] --> API[Job API Service]
  API --> PG[(PostgreSQL)]
  API --> Redis[(Redis)]
  API --> Outbox[Outbox Relay]
  Outbox --> Kafka[(Kafka jobs.requested.v1)]
  Kafka --> WorkerA[Worker Service Instance A]
  Kafka --> WorkerB[Worker Service Instance B]
  WorkerA --> PG
  WorkerB --> PG
  WorkerA --> Redis
  WorkerB --> Redis
  WorkerA --> DLQ[(Kafka jobs.requested.v1.dlt)]
  WorkerB --> DLQ


## Service Responsibilities

### Job API Service (Producer)
- Handles synchronous client API interactions.
- Performs authoritative persistence of job metadata.
- Produces domain event indirectly via transactional outbox relay.
- Serves low-latency status reads via Redis with DB fallback.

### Worker Service (Consumer)
- Owns asynchronous execution logic.
- Handles event retries, DLQ routing, and idempotent processing.
- Maintains eventual-consistent job status transitions.
- Is horizontally scalable via Kafka consumer groups.

## Data Ownership and Consistency

- PostgreSQL is the source of truth for all job lifecycle state.
- Redis is ephemeral cache only (`24h` TTL for status keys).
- Kafka carries intent and processing signals, not canonical state.

Consistency model:
- Write path: strongly consistent inside PostgreSQL transaction.
- Publish path: eventually consistent via outbox relay.
- Read path: read-through fallback from Redis to PostgreSQL.

## Database Schema

### jobs
- `id` (UUID PK)
- `job_type`
- `payload` (JSONB)
- `status` (`ACCEPTED|QUEUED|IN_PROGRESS|COMPLETED|FAILED`)
- `correlation_id`
- `created_at`, `updated_at`, `version`

### outbox_events
- `event_id` (UUID unique)
- aggregate metadata (`aggregate_id`, `aggregate_type`, `event_type`)
- routing metadata (`topic`, `partition_key`, `correlation_id`)
- `payload` (JSONB)
- delivery metadata (`status`, `retry_count`, `next_attempt_at`, `published_at`)

### processed_events
- `event_id` (UUID PK)
- `consumer_group`
- `processed_at`

## Kafka Strategy

Topic naming convention:
- `jobs.requested.v1` primary job intake stream.
- `jobs.requested.v1.dlt` dead-letter stream.

Partitioning strategy:
- Key by `jobId` for deterministic per-job ordering.
- Scale throughput by increasing partitions and consumer concurrency.

## Idempotency and Duplicate Prevention

- Worker checks `processed_events` before handling.
- Successfully processed events are written into `processed_events`.
- Duplicate deliveries are safely ignored.

This handles at-least-once delivery without double execution.

## Observability

- Correlation ID propagated from HTTP to Kafka to worker logs.
- Structured logging pattern includes `correlationId` for trace stitching.
- Micrometer + Prometheus endpoints exposed on both services.
- Kafka listener observations enabled for consumer metrics.

## Security and Hardening (Next Iteration)

- mTLS between services and Kafka.
- OAuth2/JWT for API authentication.
- Secrets management via Vault or cloud secret manager.
- Dedicated schema migrations per bounded context.
