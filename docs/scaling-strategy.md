# Scaling Strategy

## Throughput Scaling Model

The platform scales through independent control points:

- Kafka partitions (`jobs.requested.v1`)
- Worker consumer concurrency
- Number of worker instances
- Database connection pool sizing
- Outbox relay batch size and polling interval

## Horizontal Scaling

### API Service

- Scale stateless API pods independently.
- Ensure DB pool and write IOPS scale with intake traffic.
- Tune outbox relay batch and cadence to match ingress rate.

### Worker Service

- Increase partitions before adding many worker instances.
- Keep `consumer_concurrency <= partition_count` per group.
- Use autoscaling signals from lag and processing latency.

## Partition and Concurrency Guidance

- Start with 12 partitions for moderate workloads.
- For high throughput, increase to 48+ partitions based on key skew.
- Maintain key cardinality to avoid hot-partition bottlenecks.

## Backpressure Strategy

- Rate limiter at processing boundary caps downstream pressure.
- Bulkhead limits concurrent execution.
- Kafka lag acts as buffering layer during bursts.

## Storage and Data Growth

- Partition/retention policies for Kafka topics based on replay needs.
- Archive or TTL old `processed_events` records.
- Implement job-history archival strategy from PostgreSQL.

## Capacity Planning Inputs

- Target jobs/sec ingest rate
- Average processing duration per job
- Retry rate and DLQ rate
- p95 end-to-end latency SLO
- DB CPU + I/O saturation thresholds

## Future Enhancements

- Replace poller outbox relay with CDC streaming.
- Add dedicated scheduler for delayed retries and replay orchestration.
- Multi-region active/passive with regional Kafka clusters and failover.
