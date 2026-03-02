package com.portfolio.jobs.worker.service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.portfolio.jobs.common.event.JobRequestedEvent;
import com.portfolio.jobs.worker.exception.NonRetryableJobException;
import com.portfolio.jobs.worker.exception.RetryableJobException;

import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;

@Service
public class WorkerExecutionService {
    private static final Logger logger = LoggerFactory.getLogger(WorkerExecutionService.class);

    @TimeLimiter(name = "jobProcessor")
    @CircuitBreaker(name = "jobProcessor", fallbackMethod = "fallback")
    @Retry(name = "jobProcessor")
    @RateLimiter(name = "jobProcessor")
    @Bulkhead(name = "jobProcessor", type = Bulkhead.Type.SEMAPHORE)
    public CompletableFuture<Void> execute(JobRequestedEvent event) {
        return CompletableFuture.runAsync(() -> process(event.jobId(), event.payload()));
    }

    private void process(UUID jobId, Map<String, Object> payload) {
        try {
            Thread.sleep(Duration.ofMillis(200).toMillis());
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new RetryableJobException("Interrupted during job execution", interruptedException);
        }

        Object failureMode = payload.get("failureMode");
        if ("retryable".equals(failureMode)) {
            throw new RetryableJobException("Transient downstream dependency failure");
        }
        if ("non-retryable".equals(failureMode)) {
            throw new NonRetryableJobException("Validation failed in worker pipeline");
        }

        logger.info("Job execution succeeded jobId={}", jobId);
    }

    private CompletableFuture<Void> fallback(JobRequestedEvent event, Throwable throwable) {
        logger.error("Fallback activated for jobId={} message={}", event.jobId(), throwable.getMessage());
        if (throwable instanceof NonRetryableJobException) {
            return CompletableFuture.failedFuture(throwable);
        }
        return CompletableFuture.failedFuture(new RetryableJobException("Processor fallback failure", throwable));
    }
}
