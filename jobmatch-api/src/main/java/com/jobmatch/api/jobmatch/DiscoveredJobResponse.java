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
        LocalDateTime updatedAt,
        String location,
        String workMode,
        String experienceLevel,
        String source,
        String publicationDate,
        String verificationStatus,
        UUID resumeProfileId,
        String profileVersion
) {
    public DiscoveredJobResponse(
            UUID id,
            String title,
            String company,
            String originalUrl,
            Integer compatibilityScore,
            String justification,
            ApplicationStatus status,
            LocalDateTime updatedAt
    ) {
        this(id, title, company, originalUrl, compatibilityScore, justification, status, updatedAt,
                null, null, null, null, null, null, null, null);
    }
}
