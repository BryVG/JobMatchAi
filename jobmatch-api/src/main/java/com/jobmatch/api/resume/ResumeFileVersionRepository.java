package com.jobmatch.api.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ResumeFileVersionRepository extends JpaRepository<ResumeFileVersion, UUID> {
    Optional<ResumeFileVersion> findByResumeIdAndFileHash(UUID resumeId, String fileHash);
}
