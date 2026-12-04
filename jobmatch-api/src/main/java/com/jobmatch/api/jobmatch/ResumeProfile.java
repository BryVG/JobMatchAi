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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "jobmatch_profiles")
@Getter
@Setter
@NoArgsConstructor
public class ResumeProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id", nullable = true)
    private com.jobmatch.api.resume.Resume resume;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_file_version_id")
    private com.jobmatch.api.resume.ResumeFileVersion resumeFileVersion;

    @Column(name = "version_number")
    private Integer versionNumber;

    @Column(name = "profile_content_hash", length = 64)
    private String profileContentHash;

    @Column(name = "extracted_at")
    private LocalDateTime extractedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
