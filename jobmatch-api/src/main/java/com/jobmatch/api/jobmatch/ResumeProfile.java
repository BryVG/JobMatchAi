package com.jobmatch.api.jobmatch;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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

    @Size(max = 120)
    @Column(name = "target_role", length = 120)
    private String targetRole;

    @Size(max = 50)
    @Column(length = 50)
    private String seniority;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "jobmatch_profile_skills", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "skill_order")
    @Column(name = "skill", nullable = false, length = 60)
    private List<String> skills = new ArrayList<>();

    @Size(max = 120)
    @Column(length = 120)
    private String location;

    @Size(max = 30)
    @Column(name = "work_mode", length = 30)
    private String workMode;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
