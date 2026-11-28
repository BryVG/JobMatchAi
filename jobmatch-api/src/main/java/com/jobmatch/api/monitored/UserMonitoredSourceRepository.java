package com.jobmatch.api.monitored;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserMonitoredSourceRepository extends JpaRepository<UserMonitoredSource, UUID> {

    List<UserMonitoredSource> findByUserId(UUID userId);

    boolean existsByUserIdAndSourceId(UUID userId, UUID sourceId);
}