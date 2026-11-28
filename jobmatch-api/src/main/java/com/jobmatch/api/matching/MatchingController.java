package com.jobmatch.api.matching;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/matches")
@Tag(name = "Compatibilidade", description = "Análise de compatibilidade entre currículos e vagas")
public class MatchingController {

    private final MatchResultService matchResultService;

    @Autowired
    public MatchingController(MatchResultService matchResultService) {
        this.matchResultService = matchResultService;
    }

    @Operation(summary = "Analisar compatibilidade", description = "Recebe resumeId e jobId, valida se ambos existem e cria um registro de análise com status PENDING. O score não é gerado pois a integração com Gemini ainda não foi implementada.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "202", description = "Análise registrada como pendente"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Currículo ou vaga não encontrado")
    })
    @PostMapping("/analyze")
    public ResponseEntity<MatchResponseDTO> analyzeMatch(
            @Parameter(description = "ID do currículo") @RequestParam UUID resumeId,
            @Parameter(description = "ID da vaga") @RequestParam UUID jobId) {
        MatchResponseDTO result = matchResultService.analyzeMatch(resumeId, jobId);
        return ResponseEntity.status(org.springframework.http.HttpStatus.ACCEPTED).body(result);
    }

    @Operation(summary = "Listar análises de compatibilidade do usuário", description = "Lista todos os resultados de compatibilidade dos currículos de um usuário")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de análises"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<MatchResponseDTO>> listByUser(
            @Parameter(description = "ID do usuário") @PathVariable UUID userId) {
        List<MatchResponseDTO> matches = matchResultService.listByUserId(userId);
        return ResponseEntity.ok(matches);
    }
}