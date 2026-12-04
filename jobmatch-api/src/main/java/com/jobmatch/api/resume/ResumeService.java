package com.jobmatch.api.resume;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.jobmatch.ResumeProfileResponse;
import com.jobmatch.api.jobmatch.ResumeProfileService;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ResumeService {

    private static final Pattern SANITIZE_PATTERN = Pattern.compile("[^a-zA-Z0-9._-]");

    private final String uploadDir;
    private final long maxFileSize;
    private final String allowedTypes;
    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final ResumeProfileService profileService;

    public ResumeService(
            ResumeRepository resumeRepository,
            UserRepository userRepository,
            ResumeProfileService profileService,
            @Value("${resume.upload.dir:uploads/resumes}") String uploadDir,
            @Value("${resume.upload.max-file-size:1048576}") long maxFileSize,
            @Value("${resume.upload.allowed-types:application/pdf}") String allowedTypes
    ) {
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.profileService = profileService;
        this.uploadDir = uploadDir;
        this.maxFileSize = maxFileSize;
        this.allowedTypes = allowedTypes;
    }

    @Transactional
    public ResumeResponseDTO saveResume(MultipartFile file, ResumeRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com ID: " + dto.getUserId()));

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Arquivo não pode ser vazio");
        }
        String contentType = file.getContentType();
        if (contentType == null || !isAllowedType(contentType)
                || !"application/pdf".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("Tipo de arquivo não permitido. Apenas PDF é aceito.");
        }
        if (file.getSize() > maxFileSize) {
            throw new IllegalArgumentException("Arquivo excede o tamanho máximo de " + maxFileSize + " bytes");
        }

        String originalFilename = sanitizeFileName(file.getOriginalFilename());
        if (!originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Envie um arquivo PDF.");
        }
        validatePdfContent(file);

        ResumeProfileResponse profile = profileService.createInitialResume(user, file, originalFilename);
        Resume savedResume = resumeRepository.findById(profile.resumeId())
                .orElseThrow(() -> new ResourceNotFoundException("Currículo criado não pôde ser recuperado."));
        return toDto(savedResume);
    }

    public List<ResumeResponseDTO> listByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("Usuário não encontrado com ID: " + userId);
        }
        return resumeRepository.findByUserId(userId).stream().map(this::toDto).toList();
    }

    @Transactional
    public void deleteResume(UUID id) {
        Resume resume = resumeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado com ID: " + id));
        Path filePath = Paths.get(uploadDir, resume.getFileUrl());
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException exception) {
            throw new RuntimeException("Falha ao remover arquivo físico do currículo: " + exception.getMessage(), exception);
        }
        resumeRepository.delete(resume);
    }

    private boolean isAllowedType(String contentType) {
        for (String type : allowedTypes.split(",")) {
            if (type.trim().equalsIgnoreCase(contentType)) {
                return true;
            }
        }
        return false;
    }

    private String sanitizeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "curriculo.pdf";
        }
        String baseName = originalFilename.replaceAll(".*[/\\\\]", "");
        return SANITIZE_PATTERN.matcher(baseName).replaceAll("_");
    }

    private void validatePdfContent(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 5
                    || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
                throw new IllegalArgumentException("Arquivo PDF inválido: assinatura %PDF- não encontrada.");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Falha ao validar conteúdo do arquivo.", exception);
        }
    }

    private ResumeResponseDTO toDto(Resume resume) {
        return new ResumeResponseDTO(
                resume.getId(),
                resume.getUser().getId(),
                resume.getFileName(),
                resume.getFileUrl(),
                resume.getCreatedAt()
        );
    }
}
