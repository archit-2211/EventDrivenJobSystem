package com.portfolio.jobs.api.service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.portfolio.jobs.common.event.JobStatus;

@Service
public class StatusCacheService {
    private static final Duration STATUS_TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;

    public StatusCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Optional<JobStatus> findStatus(UUID jobId) {
        String value = redisTemplate.opsForValue().get(statusKey(jobId));
        if (value == null) {
            return Optional.empty();
        }
        return Optional.of(JobStatus.valueOf(value));
    }

    public void putStatus(UUID jobId, JobStatus status) {
        redisTemplate.opsForValue().set(statusKey(jobId), status.name(), STATUS_TTL);
    }

    private String statusKey(UUID jobId) {
        return "job:status:" + jobId;
    }
}
