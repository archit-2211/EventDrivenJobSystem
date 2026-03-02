package com.portfolio.jobs.worker.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.portfolio.jobs.worker.model.JobEntity;

public interface JobRepository extends JpaRepository<JobEntity, UUID> {
}
