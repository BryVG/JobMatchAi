package com.jobmatch.api.jobmatch;

import java.util.List;

public record OpportunityCandidate(
        String candidateId,
        String title,
        String company,
        String location,
        String workMode,
        String experienceLevel,
        String publicationDate,
        String descriptionText,
        String originalUrl,
        String source,
        String provider,
        String externalId,
        String verificationStatus
) {
    public OpportunityCandidate(
            String candidateId,
            String title,
            String company,
            String location,
            String originalUrl,
            String snippet
    ) {
        this(candidateId, title, company, location, null, null, null, snippet,
                originalUrl, null, null, null, "NEEDS_VERIFICATION");
    }

    public String snippet() {
        return descriptionText;
    }
}
