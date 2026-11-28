package com.jobmatch.api.source;

import java.time.LocalDateTime;
import java.util.UUID;

public class JobSourceDTO {

    private UUID id;
    private String name;
    private String baseUrl;
    private SourceType sourceType;
    private JobSourceStatus status;
    private LocalDateTime createdAt;

    public JobSourceDTO() {
    }

    public JobSourceDTO(UUID id, String name, String baseUrl, SourceType sourceType,
                        JobSourceStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.sourceType = sourceType;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public JobSourceStatus getStatus() {
        return status;
    }

    public void setStatus(JobSourceStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}