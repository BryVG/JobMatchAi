package com.jobmatch.api.jobmatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResumeProfileRepository extends JpaRepository<ResumeProfile, UUID> {

    Optional<ResumeProfile> findFirstByOrderByUpdatedAtDesc();
    List<ResumeProfile> findByResumeIdOrderByVersionNumberDesc(UUID resumeId);
    Optional<ResumeProfile> findFirstByResumeIdOrderByVersionNumberDesc(UUID resumeId);
}
