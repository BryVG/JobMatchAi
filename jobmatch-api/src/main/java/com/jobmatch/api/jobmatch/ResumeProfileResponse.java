package com.jobmatch.api.jobmatch;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ResumeProfileResponse(
        UUID id,
        UUID resumeId,
        String targetRole,
        String seniority,
        List<String> skills,
        String location,
        String workMode,
        LocalDateTime updatedAt
) {
    public ResumeProfileResponse(
            UUID id,
            String targetRole,
            String seniority,
            List<String> skills,
            String location,
            String workMode,
            LocalDateTime updatedAt
    ) {
        this(id, null, targetRole, seniority, skills, location, workMode, updatedAt);
    }
}
