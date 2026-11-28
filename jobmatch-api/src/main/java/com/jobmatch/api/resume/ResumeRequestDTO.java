package com.jobmatch.api.resume;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

@Getter 
@Setter 
@Schema(description = "Dados para cadastro de currículo")
public class ResumeRequestDTO {

    @Schema(description = "ID do usuário", example = "550e8400-e29b-41d4-a716-446655440000")
    @NotNull(message = "ID do usuário é obrigatório")
    private UUID userId;

    @Schema(description = "Nome do arquivo", example = "curriculum.pdf")
    @NotBlank(message = "Nome do arquivo é obrigatório")
    private String fileName;

    @Schema(description = "URL do arquivo", example = "https://example.com/curriculum.pdf")
    @NotBlank(message = "URL do arquivo é obrigatória")
    private String fileUrl;

    @Schema(description = "Texto extraído do currículo", example = "Exemplo de texto extraído do currículo")
    private String extractedText;

}