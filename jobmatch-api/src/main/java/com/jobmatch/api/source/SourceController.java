package com.jobmatch.api.source;

import com.jobmatch.api.monitored.UserMonitoredSourceService;
import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/sources")
@Tag(name = "Fontes de Vagas", description = "Listagem e monitoramento de fontes de vagas")
public class SourceController {

    private final JobSourceService jobSourceService;
    private final UserMonitoredSourceService monitoredSourceService;

    @Autowired
    public SourceController(JobSourceService jobSourceService,
                            UserMonitoredSourceService monitoredSourceService) {
        this.jobSourceService = jobSourceService;
        this.monitoredSourceService = monitoredSourceService;
    }

    @Operation(summary = "Listar fontes disponíveis", description = "Lista todas as fontes de vagas cadastradas")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de fontes")
    })
    @GetMapping
    public ResponseEntity<List<JobSourceDTO>> listSources() {
        List<JobSourceDTO> sources = jobSourceService.listSources();
        return ResponseEntity.ok(sources);
    }

    @Operation(summary = "Registrar monitoramento de fonte", description = "Recebe userId e sourceId e registra a solicitação de monitoramento")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Monitoramento registrado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou monitoramento duplicado"),
            @ApiResponse(responseCode = "404", description = "Usuário ou fonte não encontrado")
    })
    @PostMapping("/monitor")
    public ResponseEntity<Void> monitorSource(@Valid @RequestBody SourceMonitorRequestDTO dto) {
        monitoredSourceService.registerMonitor(dto.getUserId(), dto.getSourceId());
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED).build();
    }
}