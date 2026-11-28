package com.jobmatch.api.matching;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class MatchResponseDTO {

    private UUID id;
    private UUID resumeId;
    private UUID jobId;
    private BigDecimal compatibilityScore;
    private MatchStatus status;
    private String strengths;
    private String missingRequirements;
    private String analysis;
    private LocalDateTime createdAt;

    public MatchResponseDTO() {
    }

    public MatchResponseDTO(UUID id, UUID resumeId, UUID jobId, BigDecimal compatibilityScore,
                            MatchStatus status, String strengths, String missingRequirements,
                            String analysis, LocalDateTime createdAt) {
        this.id = id;
        this.resumeId = resumeId;
        this.jobId = jobId;
        this.compatibilityScore = compatibilityScore;
        this.status = status;
        this.strengths = strengths;
        this.missingRequirements = missingRequirements;
        this.analysis = analysis;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getResumeId() {
        return resumeId;
    }

    public void setResumeId(UUID resumeId) {
        this.resumeId = resumeId;
    }

    public UUID getJobId() {
        return jobId;
    }

    public void setJobId(UUID jobId) {
        this.jobId = jobId;
    }

    public BigDecimal getCompatibilityScore() {
        return compatibilityScore;
    }

    public void setCompatibilityScore(BigDecimal compatibilityScore) {
        this.compatibilityScore = compatibilityScore;
    }

    public MatchStatus getStatus() {
        return status;
    }

    public void setStatus(MatchStatus status) {
        this.status = status;
    }

    public String getStrengths() {
        return strengths;
    }

    public void setStrengths(String strengths) {
        this.strengths = strengths;
    }

    public String getMissingRequirements() {
        return missingRequirements;
    }

    public void setMissingRequirements(String missingRequirements) {
        this.missingRequirements = missingRequirements;
    }

    public String getAnalysis() {
        return analysis;
    }

    public void setAnalysis(String analysis) {
        this.analysis = analysis;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}