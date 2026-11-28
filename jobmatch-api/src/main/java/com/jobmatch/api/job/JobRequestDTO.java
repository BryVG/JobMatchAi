package com.jobmatch.api.job;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class JobRequestDTO {

    @NotBlank(message = "Título é obrigatório")
    private String title;

    @NotBlank(message = "Empresa é obrigatória")
    private String company;

    private String description;

    @NotBlank(message = "Localização é obrigatória")
    private String location;

    @NotNull(message = "Modalidade de trabalho é obrigatória")
    private WorkMode workMode;

    private String applicationUrl;

    @NotNull(message = "ID da fonte é obrigatório")
    private UUID sourceId;

    private String externalId;

    private LocalDateTime publishedAt;
}