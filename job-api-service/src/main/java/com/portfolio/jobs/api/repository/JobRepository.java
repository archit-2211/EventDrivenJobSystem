package com.portfolio.jobs.api.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.portfolio.jobs.api.model.JobEntity;

public interface JobRepository extends JpaRepository<JobEntity, UUID> {
}
