package com.portfolio.jobs.worker.service;

import java.time.Duration;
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

    public void putStatus(UUID jobId, JobStatus status) {
        redisTemplate.opsForValue().set("job:status:" + jobId, status.name(), STATUS_TTL);
    }
}
