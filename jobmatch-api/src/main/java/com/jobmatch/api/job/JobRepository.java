package com.jobmatch.api.job;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID>, JpaSpecificationExecutor<Job> {

    Optional<Job> findBySourceIdAndExternalId(UUID sourceId, String externalId);

    Optional<Job> findBySourceIdAndApplicationUrl(UUID sourceId, String applicationUrl);
    
    @Override
    @EntityGraph(attributePaths = "source")
    List<Job> findAll(Specification<Job> spec);

    
}