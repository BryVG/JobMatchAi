package com.jobmatch.api.job;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Vagas", description = "Consulta e cadastro de vagas de emprego")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @Operation(summary = "Listar vagas com filtros opcionais", description = "Lista vagas podendo filtrar por título, empresa, localização e modalidade")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de vagas")
    })
    @GetMapping
    public ResponseEntity<List<JobResponseDTO>> listJobs(
            @Parameter(description = "Filtrar por título") @RequestParam(required = false) String title,
            @Parameter(description = "Filtrar por empresa") @RequestParam(required = false) String company,
            @Parameter(description = "Filtrar por localização") @RequestParam(required = false) String location,
            @Parameter(description = "Filtrar por modalidade (REMOTE, HYBRID, ONSITE, UNKNOWN)") @RequestParam(required = false) WorkMode workMode) {
        
            List<JobResponseDTO> jobs = jobService.listJobs(title, company, location, workMode);
        return ResponseEntity.ok(jobs);
    }

    @Operation(summary = "Consultar vaga por ID", description = "Retorna os detalhes de uma vaga pelo ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Vaga encontrada"),
            @ApiResponse(responseCode = "404", description = "Vaga não encontrada")
    })
    @GetMapping("/{id}")
    public ResponseEntity<JobResponseDTO> getJobById(
            @Parameter(description = "ID da vaga") @PathVariable UUID id) {
        JobResponseDTO job = jobService.getJobById(id);
        return ResponseEntity.ok(job);
    }

    @Operation(summary = "Buscar vagas com filtros", description = "Recebe filtros de pesquisa no corpo da requisição e consulta vagas cadastradas")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resultado da busca"),
            @ApiResponse(responseCode = "400", description = "Filtros inválidos")
    })
    @PostMapping("/search")
    public ResponseEntity<List<JobResponseDTO>> searchJobs(@Valid @RequestBody JobSearchFilterDTO filter) {
        List<JobResponseDTO> jobs = jobService.listJobs(
                filter.getTitle(),
                filter.getCompany(),
                filter.getLocation(),
                filter.getWorkMode()
        );
        return ResponseEntity.ok(jobs);
    }

    @PostMapping
public ResponseEntity<JobResponseDTO> createJob(
        @Valid @RequestBody JobRequestDTO dto) {

    JobResponseDTO created = jobService.createJob(dto);

    return ResponseEntity.status(HttpStatus.CREATED).body(created);
}
}