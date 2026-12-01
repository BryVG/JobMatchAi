
package com.jobmatch.api.resume;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import com.jobmatch.api.jobmatch.ResumeProfileService;
import com.jobmatch.api.jobmatch.ResumeProfileResponse;

@RestController
@RequestMapping("/api/resumes")
@Tag(
        name = "Currículos",
        description = "Upload, listagem e remoção de currículos"
)
public class ResumeController {

    private final ResumeService resumeService;
    private final ResumeProfileService profileService;

    @Autowired
    public ResumeController(ResumeService resumeService, ResumeProfileService profileService) {
        this.resumeService = resumeService;
        this.profileService = profileService;
    }

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
        this.profileService = null;
    }

    @Operation(
            summary = "Upload de currículo",
            description = "Recebe um arquivo via multipart/form-data e cadastra seus metadados. O arquivo é armazenado localmente."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Currículo salvo com sucesso"),
            @ApiResponse(responseCode = "400", description = "Arquivo inválido ou ausente"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado"),
            @ApiResponse(responseCode = "500", description = "Erro interno ao salvar arquivo ou metadados")
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeResponseDTO> uploadResume(
            
            @ModelAttribute ResumeRequestDTO dto,

            @Parameter(description = "Arquivo do currículo (PDF/DOCX)")
            @RequestParam MultipartFile file){

        ResumeResponseDTO saved = resumeService.saveResume(file, dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(saved);
    }

    @Operation(
            summary = "Listar currículos do usuário",
            description = "Lista todos os currículos cadastrados para um usuário específico"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de currículos"),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ResumeResponseDTO>> listByUser(

            @Parameter(description = "ID do usuário")
            @PathVariable UUID userId) {

        List<ResumeResponseDTO> resumes = resumeService.listByUserId(userId);

        return ResponseEntity.ok(resumes);
    }

    @Operation(
            summary = "Remover currículo",
            description = "Remove um currículo e seu respectivo arquivo armazenado localmente"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Currículo removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Currículo não encontrado")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResume(

            @Parameter(description = "ID do currículo")
            @PathVariable UUID id) {

        resumeService.deleteResume(id);

        return ResponseEntity.noContent().build();
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResumeProfileResponse replaceResume(
            @PathVariable UUID id,
            @RequestParam UUID userId,
            @RequestParam("file") MultipartFile file
    ) {
        if (profileService == null) {
            throw new IllegalStateException("Serviço de versionamento de currículos não está configurado.");
        }
        return profileService.replaceResume(id, userId, file);
    }
}
