package com.jobmatch.api.jobmatch;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ResumeProfileResponse(
        UUID id,
        String targetRole,
        String seniority,
        List<String> skills,
        String location,
        String workMode,
        LocalDateTime updatedAt
) {
}
