package com.portfolio.jobs.api.controller;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateJobRequest(
        @NotBlank String jobType,
        @NotNull Map<String, Object> payload
) {
}
