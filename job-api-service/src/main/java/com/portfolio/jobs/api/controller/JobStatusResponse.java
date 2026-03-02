package com.portfolio.jobs.api.controller;

import java.util.UUID;

public record JobStatusResponse(UUID jobId, String status) {
}
