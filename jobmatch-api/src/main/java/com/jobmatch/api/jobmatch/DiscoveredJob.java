package com.jobmatch.api.jobmatch;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "jobmatch_discovered_jobs",
        uniqueConstraints = @UniqueConstraint(name = "uk_jobmatch_discovered_jobs_url", columnNames = "original_url")
)
@Getter
@Setter
@NoArgsConstructor
public class DiscoveredJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Size(max = 250)
    @Column(nullable = false, length = 250)
    private String title;

    @Size(max = 180)
    @Column(nullable = false, length = 180)
    private String company;

    @Size(max = 2048)
    @Column(name = "original_url", nullable = false, length = 2048)
    private String originalUrl;

    @Size(max = 120)
    @Column(length = 120)
    private String location;

    @Size(max = 30)
    @Column(name = "work_mode", length = 30)
    private String workMode;

    @Size(max = 50)
    @Column(name = "experience_level", length = 50)
    private String experienceLevel;

    @Size(max = 120)
    @Column(length = 120)
    private String source;

    @Column(name = "publication_date", length = 100)
    private String publicationDate;

    @Size(max = 30)
    @Column(name = "verification_status", length = 30)
    private String verificationStatus;

    @Size(max = 100)
    @Column(name = "external_id", length = 100)
    private String externalId;

    @Size(max = 600)
    @Column(name = "description_snippet", length = 600)
    private String descriptionSnippet;

    @Column(name = "opportunity_content_hash", length = 64)
    private String opportunityContentHash;

    @Min(0)
    @Max(100)
    @Column(name = "compatibility_score", nullable = false)
    private Integer compatibilityScore;

    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String justification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.SALVA;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
