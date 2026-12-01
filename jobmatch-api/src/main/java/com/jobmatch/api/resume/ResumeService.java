package com.jobmatch.api.resume;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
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
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import com.jobmatch.api.jobmatch.ResumeProfileService;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class ResumeService {

    private String uploadDir;

    private long maxFileSize;

    private String allowedTypes;

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private ResumeProfileService profileService;

    private static final Pattern SANITIZE_PATTERN = Pattern.compile("[^a-zA-Z0-9._-]");

    public ResumeService(ResumeRepository resumeRepository, UserRepository userRepository, @Value("${resume.upload.dir:uploads/resumes}") String uploadDir,
                            @Value("${resume.upload.max-file-size:1048576}") long maxFileSize,
                            @Value("${resume.upload.allowed-types:application/pdf}") String allowedTypes
        ) {
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.uploadDir = uploadDir;
        this.maxFileSize = maxFileSize;
        this.allowedTypes = allowedTypes;
    }

    @Autowired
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

        if (contentType == null || !isAllowedType(contentType)) {
            throw new IllegalArgumentException("Tipo de arquivo não permitido. Apenas PDF é aceito.");
        }
        if (!"application/pdf".equalsIgnoreCase(contentType)) {
            throw new IllegalArgumentException("Tipo de arquivo não permitido. Apenas PDF é aceito.");
        }

        if (file.getSize() > maxFileSize) {
            throw new IllegalArgumentException("Arquivo excede o tamanho máximo de " + maxFileSize + " bytes");
        }

        String originalFilename = sanitizeFileName(file.getOriginalFilename());
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Envie um arquivo PDF.");
        }

        // Valida o conteúdo real do arquivo antes de gravar no disco
        validateFileContent(file, contentType);

        if (profileService != null) {
            com.jobmatch.api.jobmatch.ResumeProfileResponse profile =
                    profileService.createInitialResume(user, file, originalFilename);
            Resume savedResume = resumeRepository.findById(profile.resumeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Currículo criado não pôde ser recuperado."));
            return toDto(savedResume);
        }

        Path uploadPath = Paths.get(uploadDir);
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            throw new RuntimeException("Não foi possível criar diretório de upload: " + uploadDir, e);
        }

        String storedFileName = UUID.randomUUID() + "_" + originalFilename;
        Path filePath = uploadPath.resolve(storedFileName);

        try {
            Files.write(filePath, file.getBytes());
        } catch (IOException e) {
            throw new RuntimeException("Erro ao salvar arquivo: " + e.getMessage(), e);
        }

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setFileName(dto.getFileName() != null && !dto.getFileName().isBlank() ? dto.getFileName() : originalFilename);
        resume.setFileUrl(storedFileName);
        resume.setExtractedText(dto.getExtractedText());

        try {
            Resume saved = resumeRepository.save(resume);
            return toDto(saved);
        } catch (Exception e) {
            try {
                Files.deleteIfExists(filePath);
            } catch (IOException ex) {
                // ignora falha na limpeza
            }
            throw new RuntimeException("Erro ao salvar currículo: " + e.getMessage(), e);
        }
    }

    public List<ResumeResponseDTO> listByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("Usuário não encontrado com ID: " + userId);
        }
        List<Resume> resumes = resumeRepository.findByUserId(userId);
        
        return resumes.stream().map(this::toDto).toList();
    }

    @Transactional
    public void deleteResume(UUID id) {
        Resume resume = resumeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado com ID: " + id));

        // Tenta remover o arquivo físico PRIMEiro. Se falhar, os metadados permanecem no banco.
        Path filePath = Paths.get(uploadDir, resume.getFileUrl());
        try {
            if (!Files.deleteIfExists(filePath)) {
                // Arquivo não existe no disco; prossegue com exclusão do banco pois não há arquivo órfão
            }
        } catch (IOException e) {
            // Falha na remoção do arquivo físico: NÃO exclui os metadados do banco.
            throw new RuntimeException("Falha ao remover arquivo físico do currículo: " + e.getMessage(), e);
        }

        // Arquivo removido com sucesso (ou não existia): agora exclui os metadados do banco
        resumeRepository.delete(resume);
    }

    private boolean isAllowedType(String contentType) {
        String[] types = allowedTypes.split(",");
        for (String type : types) {
            if (type.trim().equals(contentType)) {
                return true;
            }
        }
        return false;
    }

    private String sanitizeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "arquivo";
        }
        String baseName = originalFilename.replaceAll(".*[/\\\\]", "");
        return SANITIZE_PATTERN.matcher(baseName).replaceAll("_");
    }

    private void validateFileContent(MultipartFile file, String contentType) {
        try {
            byte[] bytes = file.getBytes();
            if ("application/pdf".equals(contentType)) {
                validatePdfContent(bytes);
            } else if ("application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(contentType)) {
                validateDocxContent(bytes);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Falha ao validar conteúdo do arquivo: " + e.getMessage(), e);
        }
    }

    private void validatePdfContent(byte[] bytes) {
        if (bytes.length < 5) {
            throw new IllegalArgumentException("Arquivo PDF inválido: muito curto para conter assinatura.");
        }
        String header = new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII);
        if (!"%PDF-".equals(header)) {
            throw new IllegalArgumentException("Arquivo PDF inválido: assinatura %PDF- não encontrada.");
        }
    }

    private void validateDocxContent(byte[] bytes) {
        java.io.File tempFile = null;
        try {
            tempFile = toTempFile(bytes);
            try (ZipFile zipFile = new ZipFile(tempFile)) {
                boolean hasContentTypes = false;
                boolean hasDocumentXml = false;
                
                Enumeration<? extends ZipEntry> entries = zipFile.entries();

                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();

                    String name = entry.getName();

                    if ("[Content_Types].xml".equals(name)) {
                        hasContentTypes = true;
                    }

                    if ("word/document.xml".equals(name)) {
                        hasDocumentXml = true;
                    }

                    if (hasContentTypes && hasDocumentXml) {
                        return;
                    }
                }   
            throw new IllegalArgumentException("Arquivo DOCX inválido: componentes essenciais do Office não encontrados.");
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Arquivo DOCX inválido: não é um pacote ZIP válido.", e);
        } finally {
            if (tempFile != null) {
                tempFile.delete();
            }
        }
    }

    private java.io.File toTempFile(byte[] bytes) throws IOException {
        java.io.File tempFile = java.io.File.createTempFile("docx-validation-", ".zip");
        tempFile.deleteOnExit();
        Files.write(tempFile.toPath(), bytes);
        return tempFile;
    }
    private ResumeResponseDTO toDto(Resume resume) {
        return new ResumeResponseDTO(
                resume.getId(),
                resume.getUser().getId(),
                resume.getFileName(),
                resume.getFileUrl(),
                resume.getExtractedText(),
                resume.getCreatedAt()
        );
    }
}