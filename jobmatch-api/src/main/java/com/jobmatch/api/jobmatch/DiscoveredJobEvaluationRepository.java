package com.jobmatch.api.jobmatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiscoveredJobEvaluationRepository extends JpaRepository<DiscoveredJobEvaluation, UUID> {
    Optional<DiscoveredJobEvaluation> findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
            UUID discoveredJobId,
            UUID resumeProfileId,
            String opportunityContentHash
    );

    List<DiscoveredJobEvaluation> findByDiscoveredJobId(UUID discoveredJobId);

    Optional<DiscoveredJobEvaluation> findFirstByDiscoveredJobIdAndResumeProfileIdOrderByUpdatedAtDesc(
            UUID discoveredJobId,
            UUID resumeProfileId
    );

    List<DiscoveredJobEvaluation> findByResumeProfile_Resume_IdOrderByAnalyzedAtDesc(UUID resumeId);
}
