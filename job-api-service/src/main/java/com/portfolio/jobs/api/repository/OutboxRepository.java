package com.portfolio.jobs.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.portfolio.jobs.api.model.OutboxEventEntity;

public interface OutboxRepository extends JpaRepository<OutboxEventEntity, Long>, OutboxRepositoryCustom {
}
