package com.jobmatch.api.jobmatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResumeProfileRepository extends JpaRepository<ResumeProfile, UUID> {

    List<ResumeProfile> findByResumeIdOrderByVersionNumberDesc(UUID resumeId);
}
