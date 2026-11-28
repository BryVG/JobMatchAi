package com.jobmatch.api.matching;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class MatchAnalyzeRequestDTO {

    @NotNull(message = "ID do currículo é obrigatório")
    private UUID resumeId;

    @NotNull(message = "ID da vaga é obrigatório")
    private UUID jobId;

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
}