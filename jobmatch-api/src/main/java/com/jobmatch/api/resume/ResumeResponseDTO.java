package com.jobmatch.api.resume;

import java.time.LocalDateTime;
import java.util.UUID;

public class ResumeResponseDTO {

    private UUID id;
    private UUID userId;
    private String fileName;
    private String fileUrl;
    private String extractedText;
    private LocalDateTime createdAt;

    public ResumeResponseDTO() {
    }

    public ResumeResponseDTO(UUID id, UUID userId, String fileName, String fileUrl,
                             String extractedText, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.fileName = fileName;
        this.fileUrl = fileUrl;
        this.extractedText = extractedText;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}