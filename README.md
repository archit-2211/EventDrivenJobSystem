# Event-Driven Distributed Job Processing Platform

This project is a production-style implementation of an **event-driven job processing system** built using Java, Spring Boot, Kafka, PostgreSQL, Redis, and Resilience4j.

The goal of this platform is simple:

> Accept jobs reliably, process them asynchronously, and remain resilient under failure and scale.

Instead of tightly coupled synchronous APIs, the system uses **Kafka as an event backbone**, allowing services to evolve independently while maintaining strong consistency guarantees.

---

## Why This Project Exists

Modern backend systems rarely execute heavy work inside HTTP requests.
Long-running operations — report generation, media processing, ML workflows, financial calculations — are handled asynchronously.

This project demonstrates how such systems are built in real production environments.

Key design goals:

* Reliable event publishing
* Safe retry behavior
* Horizontal scalability
* Failure isolation
* Observable and debuggable workflows

---

## System Overview

The platform is composed of two main services supported by shared infrastructure.

### `job-api-service` — Job Ingestion & Event Publisher

This service is responsible for accepting incoming jobs and turning them into events.

Responsibilities:

* Accept job submissions through REST APIs
* Persist jobs as the source of truth in PostgreSQL
* Publish events safely using the **Transactional Outbox Pattern**
* Provide fast job-status queries (Redis-first, PostgreSQL fallback)

Rather than publishing directly to Kafka during request processing, events are written to an **outbox table** within the same database transaction. A background relay publishes them asynchronously to Kafka.

This design eliminates the classic dual-write problem between databases and message brokers.

---

### `worker-service` — Distributed Job Execution

Workers consume job events from Kafka and execute them asynchronously.

Features:

* Consumer groups for horizontal scaling
* Idempotent processing using a `processed_events` ledger
* Resilience4j protections around job execution
* Retry handling and Dead-Letter Topic routing
* Status updates persisted in PostgreSQL and cached in Redis

Multiple workers can run simultaneously without risking duplicate execution.

---

## Infrastructure Components

**Kafka**
Acts as the central event transport layer.
Provides durable, partitioned, high-throughput messaging.

**PostgreSQL**
The authoritative data store and system of record.

**Redis**
Used as a performance optimization layer for fast job status lookups.

---

## Repository Structure

```
.
├── architecture/        → System architecture documentation
├── docs/                → Design decisions & operational notes
├── common/              → Shared event contracts & utilities
├── job-api-service/     → Producer + Outbox relay
├── worker-service/      → Kafka consumer + processor
├── docker-compose.yml   → Local development environment
└── pom.xml              → Maven multi-module root
```

---

## Kafka Design

**Primary Topic**

```
jobs.requested.v1
```

**Dead Letter Topic**

```
jobs.requested.v1.dlt
```

Events are partitioned by `jobId`, ensuring:

* ordering within a single job
* parallel execution across many jobs

Default configuration uses 12 partitions to allow horizontal scaling.

---

## Event Model

```json
{
  "eventId": "uuid",
  "jobId": "uuid",
  "jobType": "string",
  "payload": {"key": "value"},
  "correlationId": "string",
  "createdAt": "timestamp"
}
```

Correlation IDs propagate across services for tracing and debugging.

---

## Reliable Event Publishing (Outbox Pattern)

Publishing events directly inside request handlers risks data inconsistency if Kafka becomes unavailable.

This project uses the **Transactional Outbox Pattern**:

1. Insert job into `jobs`
2. Insert event into `outbox_events`
3. Commit database transaction
4. Background relay publishes events to Kafka
5. Event marked as `PUBLISHED`

This guarantees that every persisted job eventually produces an event.

---

## Idempotent Job Processing

Kafka provides *at-least-once* delivery.
Consumers must therefore tolerate duplicates.

Workers maintain a `processed_events` table keyed by `event_id`.
If an event is replayed, execution is safely skipped.

This approach approximates exactly-once processing semantics.

---

## Resilience Strategy

Job execution is guarded using **Resilience4j**:

* Circuit Breaker — prevents cascading failures
* Retry with exponential backoff
* Time Limiter — prevents hung executions
* Bulkhead — isolates concurrent workloads
* Rate Limiter — protects downstream dependencies

Failures exceeding retry thresholds are routed to the Dead-Letter Topic for investigation or replay.

---

## Database Model

Core tables:

* `jobs` — source-of-truth job metadata and status
* `outbox_events` — reliable publishing queue
* `processed_events` — idempotency ledger

PostgreSQL remains authoritative; Redis is purely a cache.

---

## Running the Platform Locally

Start the full environment:

```bash
docker compose up --build
```

Services:

* API → http://localhost:8080
* Worker info → http://localhost:8081/internal/info
* Metrics → `/actuator/prometheus`

---

## Example Usage

Create a job:

```bash
curl -X POST http://localhost:8080/api/v1/jobs \
  -H "Content-Type: application/json" \
  -H "X-Correlation-ID: demo-id" \
  -d '{
        "jobType": "REPORT_GENERATION",
        "payload": {
          "accountId": "ACCT-1001"
        }
      }'
```

Fetch job status:

```bash
curl http://localhost:8080/api/v1/jobs/{jobId}
```

---

## Production Notes

* PostgreSQL is the system of record.
* Redis improves read latency but can be safely rebuilt.
* Outbox polling can evolve into Debezium CDC for lower latency.
* Delivery guarantees follow **at-least-once + idempotent consumers**.
* Dead-letter events should feed an operator replay workflow.

---

## What This Project Demonstrates

This repository is not a CRUD example — it models how modern distributed systems handle asynchronous workloads:

* Event-driven architecture
* Reliable messaging
* Failure-aware design
* Horizontal scalability
* Operational observability

It reflects patterns commonly used in large-scale backend systems at companies operating high-throughput event pipelines.
