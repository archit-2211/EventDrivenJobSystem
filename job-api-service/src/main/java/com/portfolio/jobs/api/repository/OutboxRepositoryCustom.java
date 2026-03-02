package com.portfolio.jobs.api.repository;

import java.util.List;

import com.portfolio.jobs.api.model.OutboxEventEntity;

public interface OutboxRepositoryCustom {
    List<OutboxEventEntity> lockNextBatch(int batchSize);
}
