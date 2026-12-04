package com.jobmatch.api.jobmatch;

import java.time.LocalDateTime;
import java.util.UUID;

public record ResumeProfileResponse(
        UUID id,
        UUID resumeId,
        Integer versionNumber,
        String fileName,
        String fileHash,
        Long fileSize,
        String mimeType,
        String fileState,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
