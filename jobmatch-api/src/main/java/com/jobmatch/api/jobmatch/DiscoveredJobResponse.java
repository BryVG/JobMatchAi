package com.jobmatch.api.jobmatch;

import java.time.LocalDateTime;
import java.util.UUID;

public record DiscoveredJobResponse(
        UUID id,
        String title,
        String company,
        String originalUrl,
        Integer compatibilityScore,
        String justification,
        ApplicationStatus status,
        LocalDateTime updatedAt
) {
}
