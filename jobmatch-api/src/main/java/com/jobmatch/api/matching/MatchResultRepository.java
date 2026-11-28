package com.jobmatch.api.matching;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MatchResultRepository extends JpaRepository<MatchResult, UUID> {

    List<MatchResult> findByResumeId(UUID resumeId);

    List<MatchResult> findByJobId(UUID jobId);

    List<MatchResult> findByResumeUserId(UUID userId);
}