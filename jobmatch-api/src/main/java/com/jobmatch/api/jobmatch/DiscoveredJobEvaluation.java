package com.jobmatch.api.jobmatch;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "jobmatch_discovered_job_evaluations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_job_evaluation_profile_opportunity",
                columnNames = {"discovered_job_id", "resume_profile_id", "opportunity_content_hash"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class DiscoveredJobEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discovered_job_id", nullable = false)
    private DiscoveredJob discoveredJob;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_profile_id", nullable = false)
    private ResumeProfile resumeProfile;

    @Min(0)
    @Max(100)
    @Column(name = "compatibility_score", nullable = false)
    private Integer compatibilityScore;

    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String justification;

    @Column(name = "profile_content_hash", length = 64)
    private String profileContentHash;

    @Column(name = "opportunity_content_hash", nullable = false, length = 64)
    private String opportunityContentHash;

    @Column(length = 100)
    private String model;

    @Column(name = "analyzed_at", nullable = false)
    private LocalDateTime analyzedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
