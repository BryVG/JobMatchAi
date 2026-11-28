package com.jobmatch.api.jobmatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiscoveredJobRepository extends JpaRepository<DiscoveredJob, UUID> {

    Optional<DiscoveredJob> findByOriginalUrl(String originalUrl);

    List<DiscoveredJob> findAllByOrderByCompatibilityScoreDescUpdatedAtDesc();
}
