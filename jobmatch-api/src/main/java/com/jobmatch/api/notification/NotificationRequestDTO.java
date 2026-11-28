package com.jobmatch.api.notification;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class NotificationRequestDTO {

    @NotNull(message = "ID do usuário é obrigatório")
    private UUID userId;

    @NotNull(message = "ID do match é obrigatório")
    private UUID matchResultId;

    @NotNull(message = "Tipo de notificação é obrigatório")
    private NotificationType type;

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
}