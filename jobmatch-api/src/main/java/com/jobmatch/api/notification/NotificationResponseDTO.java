package com.jobmatch.api.notification;

import java.time.LocalDateTime;
import java.util.UUID;

public class NotificationResponseDTO {

    private UUID id;
    private UUID userId;
    private UUID matchResultId;
    private NotificationType type;
    private NotificationStatus status;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;

    public NotificationResponseDTO() {
    }

    public NotificationResponseDTO(UUID id, UUID userId, UUID matchResultId,
                                   NotificationType type, NotificationStatus status,
                                   LocalDateTime sentAt, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.matchResultId = matchResultId;
        this.type = type;
        this.status = status;
        this.sentAt = sentAt;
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

    public UUID getMatchResultId() {
        return matchResultId;
    }

    public void setMatchResultId(UUID matchResultId) {
        this.matchResultId = matchResultId;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public void setStatus(NotificationStatus status) {
        this.status = status;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}