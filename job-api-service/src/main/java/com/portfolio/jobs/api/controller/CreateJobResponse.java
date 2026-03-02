package com.portfolio.jobs.api.controller;

import java.util.UUID;

public record CreateJobResponse(UUID jobId, String status) {
}
