package com.jobmatch.api.source;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class SourceMonitorRequestDTO {

    @NotNull(message = "ID do usuário é obrigatório")
    private UUID userId;

    @NotNull(message = "ID da fonte é obrigatório")
    private UUID sourceId;

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public UUID getSourceId() {
        return sourceId;
    }

    public void setSourceId(UUID sourceId) {
        this.sourceId = sourceId;
    }
}