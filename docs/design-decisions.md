# Design Decisions

## 1. Outbox Pattern Instead of Direct Kafka Publish

Decision:
- Use transactional outbox for reliable publish from API service.

Why:
- Avoid dual-write anomaly (DB commit succeeds but Kafka publish fails, or reverse).

Tradeoff:
- Adds relay complexity and slight publish latency.

Production impact:
- Predictable durability and replay capability.

## 2. At-Least-Once + Idempotent Consumers Instead of Exactly-Once End-to-End

Decision:
- Use Kafka at-least-once semantics and enforce idempotency in worker.

Why:
- End-to-end exactly-once across DB + Kafka + business side effects is expensive and brittle.

Tradeoff:
- Requires event ledger (`processed_events`) and careful status transitions.

Production impact:
- Easier operations with strong practical correctness.

## 3. Redis as Cache Only

Decision:
- Keep PostgreSQL as source of truth, Redis for fast lookup.

Why:
- Operational safety and simpler recovery.

Tradeoff:
- Occasional cache misses introduce DB reads.

Production impact:
- Enables low latency while retaining correctness.

## 4. Resilience at Worker Boundary

Decision:
- Apply CircuitBreaker, Retry, TimeLimiter, Bulkhead, and RateLimiter around execution.

Why:
- Worker is failure surface for downstream dependencies.

Tradeoff:
- More tuning knobs, needs SLO-based calibration.

Production impact:
- Better fault isolation and controlled degradation.

## 5. Kafka Partition Key = jobId

Decision:
- Route by `jobId`.

Why:
- Ensures in-order processing for events affecting same job.

Tradeoff:
- Hot keys can create per-partition skew.

Production impact:
- Deterministic ordering with scalable parallelism.

## 6. Lessons Learned

- Reliability patterns (outbox + idempotency) are more valuable than optimistic low-latency paths.
- DLQ handling requires explicit operational ownership, not just a topic.
- Throughput depends more on partition/concurrency calibration than raw instance count.
- Correlation IDs become mandatory once asynchronous boundaries are introduced.
