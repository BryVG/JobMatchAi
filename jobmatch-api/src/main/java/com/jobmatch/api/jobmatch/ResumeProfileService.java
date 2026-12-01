package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeFileVersion;
import com.jobmatch.api.resume.ResumeFileVersionRepository;
import com.jobmatch.api.resume.ResumeRepository;
import com.jobmatch.api.user.User;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ResumeProfileService {

    private static final long MAX_PDF_SIZE = 1024L * 1024L;
    private static final int MAX_TEXT_LENGTH = 100_000;
    private static final int MAX_SKILLS = 40;

    private final ResumeProfileRepository profileRepository;
    private ResumeRepository resumeRepository;
    private ResumeFileVersionRepository fileVersionRepository;
    private String uploadDir;
    private final ResumeProfileExtractor profileExtractor = new ResumeProfileExtractor();

    public ResumeProfileService(ResumeProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Autowired
    public ResumeProfileService(
            ResumeProfileRepository profileRepository,
            ResumeRepository resumeRepository,
            ResumeFileVersionRepository fileVersionRepository,
            @Value("${resume.upload.dir:uploads/resumes}") String uploadDir
    ) {
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.fileVersionRepository = fileVersionRepository;
        this.uploadDir = uploadDir;
    }

    @Transactional
    public ResumeProfileResponse extractAndSave(MultipartFile file, String text) {
        String resumeText = getResumeText(file, text);
        if (resumeText.isBlank()) {
            throw new IllegalArgumentException("Não foi possível extrair texto. PDFs digitalizados sem camada de texto não são suportados.");
        }

        ResumeProfileExtractor.ProfileFields fields = profileExtractor.extract(resumeText);
        ResumeProfile profile = new ResumeProfile();
        profile.setTargetRole(fields.targetRole());
        profile.setSeniority(fields.seniority());
        profile.setSkills(fields.skills().stream().limit(MAX_SKILLS).toList());
        profile.setLocation(fields.location());
        profile.setWorkMode(fields.workMode());
        profile.setProfileContentHash(hash(normalizeProfileContent(fields)));
        profile.setExtractedAt(LocalDateTime.now());
        profile.setVersionNumber(1);
        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public ResumeProfileResponse createInitialResume(User user, MultipartFile file, String displayName) {
        String resumeText = getResumeText(file, null);
        if (resumeText.isBlank()) {
            throw new IllegalArgumentException("Não foi possível extrair texto do PDF.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new IllegalArgumentException("Não foi possível ler o PDF informado.", exception);
        }

        Path finalPath = null;
        try {
            finalPath = writePdfFile(file, bytes);
            Resume resume = new Resume();
            resume.setUser(user);
            resume.setFileName(displayName);
            resume.setFileUrl(finalPath.getFileName().toString());
            resume.setExtractedText(resumeText);
            Resume savedResume = resumeRepository.saveAndFlush(resume);

            ResumeFileVersion fileVersion = createFileVersion(savedResume, file, finalPath, bytes);
            fileVersion = fileVersionRepository.saveAndFlush(fileVersion);

            ResumeProfile profile = createProfile(savedResume, fileVersion, resumeText);
            profile = profileRepository.saveAndFlush(profile);

            savedResume.setFileUrl(finalPath.getFileName().toString());
            savedResume.setCurrentProfile(profile);
            resumeRepository.saveAndFlush(savedResume);
            return toResponse(profile);
        } catch (RuntimeException exception) {
            if (finalPath != null) {
                deleteQuietly(finalPath);
            }
            throw exception;
        }
    }

    @Transactional
    public ResumeProfileResponse replaceResume(UUID resumeId, UUID userId, MultipartFile file) {
        if (resumeRepository == null || fileVersionRepository == null) {
            throw new IllegalStateException("Serviço de versionamento de currículos não está configurado.");
        }
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        ResumeFileVersion previousFileVersion = resume.getCurrentProfile() == null
                ? null
                : resume.getCurrentProfile().getResumeFileVersion();

        String resumeText;
        byte[] bytes;
        try {
            bytes = file.getBytes();
            resumeText = getResumeText(file, null);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Não foi possível ler o PDF informado.", exception);
        }
        if (resumeText.isBlank()) {
            throw new IllegalArgumentException("Não foi possível extrair texto do PDF.");
        }

        Path uploadPath = Paths.get(uploadDir);
        Path finalPath;
        try {
            Files.createDirectories(uploadPath);
            String originalName = sanitizeFileName(file.getOriginalFilename());
            String storedName = UUID.randomUUID() + "_" + originalName;
            finalPath = uploadPath.resolve(storedName);
            Files.write(finalPath, bytes);
        } catch (IOException exception) {
            throw new RuntimeException("Não foi possível salvar o novo PDF.", exception);
        }

        try {
            ResumeFileVersion fileVersion = createFileVersion(resume, file, finalPath, bytes);
            fileVersion = fileVersionRepository.saveAndFlush(fileVersion);

            ResumeProfile profile = createProfile(resume, fileVersion, resumeText);
            profile = profileRepository.saveAndFlush(profile);

            resume.setFileName(file.getOriginalFilename());
            resume.setFileUrl(fileVersion.getFileUrl());
            resume.setExtractedText(resumeText);
            resume.setCurrentProfile(profile);
            resumeRepository.saveAndFlush(resume);

            registerPostCommitReplacement(resume, previousFileVersion, finalPath);

            return toResponse(profile);
        } catch (RuntimeException exception) {
            deleteQuietly(finalPath);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public ResumeProfileResponse getProfile() {
        return profileRepository.findFirstByOrderByUpdatedAtDesc()
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Ainda não há perfil de currículo cadastrado."));
    }

    @Transactional(readOnly = true)
    public ResumeProfileResponse getProfile(UUID resumeId, UUID userId) {
        if (resumeRepository == null) {
            throw new IllegalStateException("Serviço de currículos não está configurado.");
        }
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        if (resume.getCurrentProfile() == null) {
            throw new ResourceNotFoundException("O currículo ainda não possui um perfil atual processado.");
        }
        return toResponse(resume.getCurrentProfile());
    }

    @Transactional
    public ResumeProfileResponse updateProfile(ResumeProfileUpdateRequest request) {
        ResumeProfile profile = profileRepository.findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(() -> new ResourceNotFoundException("Envie um currículo antes de editar o perfil."));

        profile.setTargetRole(sanitize(request.targetRole(), 120));
        profile.setSeniority(sanitize(request.seniority(), 50));
        profile.setLocation(sanitizeLocation(request.location()));
        profile.setWorkMode(sanitize(request.workMode(), 30));
        List<String> skills = request.skills() == null
                ? List.of()
                : request.skills().stream()
                .filter(skill -> skill != null && !skill.isBlank())
                .map(skill -> sanitize(skill, 60))
                .filter(skill -> skill != null && !skill.isBlank())
                .distinct()
                .limit(MAX_SKILLS)
                .toList();
        profile.setSkills(new ArrayList<>(skills));
        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public ResumeProfileResponse updateProfile(
            UUID resumeId,
            UUID userId,
            ResumeProfileUpdateRequest request
    ) {
        if (resumeRepository == null) {
            throw new IllegalStateException("Serviço de currículos não está configurado.");
        }
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        ResumeProfile current = resume.getCurrentProfile();
        if (current == null) {
            throw new ResourceNotFoundException("O currículo ainda não possui um perfil atual processado.");
        }

        int nextVersion = profileRepository.findByResumeIdOrderByVersionNumberDesc(resumeId).stream()
                .map(profile -> profile.getVersionNumber() == null ? 0 : profile.getVersionNumber())
                .findFirst()
                .orElse(0) + 1;

        ResumeProfile version = new ResumeProfile();
        version.setResume(resume);
        version.setResumeFileVersion(current.getResumeFileVersion());
        version.setVersionNumber(nextVersion);
        version.setTargetRole(sanitize(request.targetRole(), 120));
        version.setSeniority(sanitize(request.seniority(), 50));
        version.setLocation(sanitizeLocation(request.location()));
        version.setWorkMode(sanitize(request.workMode(), 30));
        version.setSkills(request.skills() == null
                ? new ArrayList<>()
                : request.skills().stream()
                .filter(skill -> skill != null && !skill.isBlank())
                .map(skill -> sanitize(skill, 60))
                .filter(skill -> skill != null && !skill.isBlank())
                .distinct()
                .limit(MAX_SKILLS)
                .toList());
        version.setProfileContentHash(hash(resume.getExtractedText()));
        version.setExtractedAt(LocalDateTime.now());
        version = profileRepository.saveAndFlush(version);
        resume.setCurrentProfile(version);
        resumeRepository.saveAndFlush(resume);
        return toResponse(version);
    }

    private String getResumeText(MultipartFile file, String text) {
        boolean hasFile = file != null && !file.isEmpty();
        boolean hasText = text != null && !text.isBlank();
        if (hasFile == hasText) {
            throw new IllegalArgumentException("Envie exatamente um arquivo PDF ou texto de currículo.");
        }
        if (hasText) {
            if (text.length() > MAX_TEXT_LENGTH) {
                throw new IllegalArgumentException("O texto do currículo excede o limite de 100.000 caracteres.");
            }
            return text;
        }
        if (file.getSize() > MAX_PDF_SIZE) {
            throw new IllegalArgumentException("O PDF excede o limite de 1 MB.");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")
                || file.getContentType() == null || !file.getContentType().equalsIgnoreCase("application/pdf")) {
            throw new IllegalArgumentException("Envie um arquivo PDF com MIME type application/pdf.");
        }
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            return new PDFTextStripper().getText(document);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalArgumentException("Não foi possível ler o PDF enviado.", exception);
        }
    }

    private String sanitize(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String safe = PiiRedactor.redactField(value).replaceAll("[\\r\\n\\t]", " ").trim();
        return safe.length() <= maxLength ? safe : safe.substring(0, maxLength);
    }

    private String sanitizeLocation(String value) {
        String safe = sanitize(value, 120);
        if (safe == null || safe.matches(".*\\d.*")
                || safe.toLowerCase().matches(".*\\b(rua|avenida|av\\.?|bairro|cep|address|street)\\b.*")) {
            return null;
        }
        return safe;
    }

    private String sanitizeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "curriculo.pdf";
        }
        return originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private Path writePdfFile(MultipartFile file, byte[] bytes) {
        try {
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);
            String storedName = UUID.randomUUID() + "_" + sanitizeFileName(file.getOriginalFilename());
            Path finalPath = uploadPath.resolve(storedName);
            Files.write(finalPath, bytes);
            return finalPath;
        } catch (IOException exception) {
            throw new RuntimeException("Não foi possível salvar o novo PDF.", exception);
        }
    }

    private ResumeFileVersion createFileVersion(
            Resume resume,
            MultipartFile file,
            Path finalPath,
            byte[] bytes
    ) {
        ResumeFileVersion fileVersion = new ResumeFileVersion();
        fileVersion.setResume(resume);
        fileVersion.setFileName(file.getOriginalFilename());
        fileVersion.setFileUrl(finalPath.getFileName().toString());
        fileVersion.setFileHash(hash(bytes));
        fileVersion.setFileSize((long) bytes.length);
        fileVersion.setMimeType(file.getContentType());
        fileVersion.setState(ResumeFileVersion.State.CONFIRMED);
        return fileVersion;
    }

    private ResumeProfile createProfile(
            Resume resume,
            ResumeFileVersion fileVersion,
            String resumeText
    ) {
        ResumeProfileExtractor.ProfileFields fields = profileExtractor.extract(resumeText);
        int nextVersion = profileRepository.findByResumeIdOrderByVersionNumberDesc(resume.getId()).stream()
                .map(profile -> profile.getVersionNumber() == null ? 0 : profile.getVersionNumber())
                .findFirst()
                .orElse(0) + 1;

        ResumeProfile profile = new ResumeProfile();
        profile.setResume(resume);
        profile.setResumeFileVersion(fileVersion);
        profile.setVersionNumber(nextVersion);
        profile.setTargetRole(fields.targetRole());
        profile.setSeniority(fields.seniority());
        profile.setSkills(fields.skills().stream().limit(MAX_SKILLS).toList());
        profile.setLocation(fields.location());
        profile.setWorkMode(fields.workMode());
        profile.setProfileContentHash(hash(resumeText));
        profile.setExtractedAt(LocalDateTime.now());
        return profile;
    }

    private void registerPostCommitReplacement(
            Resume resume,
            ResumeFileVersion previousFileVersion,
            Path newFinalPath
    ) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                if (previousFileVersion != null) {
                    previousFileVersion.setState(ResumeFileVersion.State.DELETED);
                    fileVersionRepository.save(previousFileVersion);
                    deleteQuietly(Paths.get(uploadDir).resolve(previousFileVersion.getFileUrl()));
                }
            }

            @Override
            public void afterCompletion(int status) {
                if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                    deleteQuietly(newFinalPath);
                }
            }
        });
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private String normalizeProfileContent(ResumeProfileExtractor.ProfileFields fields) {
        return String.join("|",
                fields.targetRole() == null ? "" : fields.targetRole().trim(),
                fields.seniority() == null ? "" : fields.seniority().trim(),
                String.join(",", fields.skills()),
                fields.location() == null ? "" : fields.location().trim(),
                fields.workMode() == null ? "" : fields.workMode().trim()
        );
    }

    private String hash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest(data);
            StringBuilder value = new StringBuilder();
            for (byte item : result) {
                value.append(String.format("%02x", item));
            }
            return value.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível calcular o hash do conteúdo.", exception);
        }
    }

    private String hash(String value) {
        return hash(value.getBytes(StandardCharsets.UTF_8));
    }

    private ResumeProfileResponse toResponse(ResumeProfile profile) {
        return new ResumeProfileResponse(
                profile.getId(),
                profile.getResume() == null ? null : profile.getResume().getId(),
                profile.getTargetRole(),
                profile.getSeniority(),
                List.copyOf(profile.getSkills()),
                profile.getLocation(),
                profile.getWorkMode(),
                profile.getUpdatedAt()
        );
    }
}
