package com.portfolio.jobs.api.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.portfolio.jobs.api.model.OutboxEventEntity;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class OutboxRepositoryImpl implements OutboxRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<OutboxEventEntity> lockNextBatch(int batchSize) {
        return entityManager.createNativeQuery(
                        """
                        SELECT *
                        FROM outbox_events
                        WHERE status IN ('NEW', 'FAILED')
                          AND (next_attempt_at IS NULL OR next_attempt_at <= now())
                        ORDER BY created_at
                        LIMIT :batchSize
                        FOR UPDATE SKIP LOCKED
                        """, OutboxEventEntity.class)
                .setParameter("batchSize", batchSize)
                .getResultList();
    }
}
