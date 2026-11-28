package com.jobmatch.api.jobmatch;

import jakarta.validation.constraints.Size;

import java.util.List;

public record ResumeProfileUpdateRequest(
        @Size(max = 120) String targetRole,
        @Size(max = 50) String seniority,
        @Size(max = 40) List<@Size(max = 60) String> skills,
        @Size(max = 120) String location,
        @Size(max = 30) String workMode
) {
}
