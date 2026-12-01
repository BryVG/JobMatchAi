package com.jobmatch.api.jobmatch;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record JobDiscoveryRequest(
        @NotNull UUID userId,
        @NotNull UUID resumeId,
        @Size(max = 120) String targetRole,
        @Size(max = 120) String location,
        @Min(1) @Max(500) Integer radiusKm,
        @Size(max = 50) String experienceLevel,
        @Min(1) @Max(25) Integer limit
) {
}
