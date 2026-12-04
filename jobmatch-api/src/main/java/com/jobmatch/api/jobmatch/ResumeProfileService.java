package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;
import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeFileVersion;
import com.jobmatch.api.resume.ResumeFileVersionRepository;
import com.jobmatch.api.resume.ResumeRepository;
import com.jobmatch.api.user.User;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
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

    private final ResumeProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeFileVersionRepository fileVersionRepository;
    private final String uploadDir;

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
    public ResumeProfileResponse createInitialResume(User user, MultipartFile file, String displayName) {
        String resumeText = getResumeText(file);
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
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        ResumeFileVersion previousFileVersion = resume.getCurrentProfile() == null
                ? null
                : resume.getCurrentProfile().getResumeFileVersion();
        String previousFileUrl = previousFileVersion == null
                ? resume.getFileUrl()
                : previousFileVersion.getFileUrl();

        String resumeText;
        byte[] bytes;
        try {
            resumeText = getResumeText(file);
            bytes = file.getBytes();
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

            registerPostCommitReplacement(previousFileVersion, previousFileUrl, finalPath);

            return toResponse(profile);
        } catch (RuntimeException exception) {
            deleteQuietly(finalPath);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public ResumeProfileResponse getProfile(UUID resumeId, UUID userId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        if (resume.getCurrentProfile() == null) {
            throw new ResourceNotFoundException("O currículo ainda não possui um perfil atual processado.");
        }
        return toResponse(resume.getCurrentProfile());
    }

    @Transactional(readOnly = true)
    public List<ResumeProfileResponse> getVersions(UUID resumeId, UUID userId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        return profileRepository.findByResumeIdOrderByVersionNumberDesc(resume.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private String getResumeText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Envie um arquivo PDF não vazio.");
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
        int nextVersion = profileRepository.findByResumeIdOrderByVersionNumberDesc(resume.getId()).stream()
                .map(profile -> profile.getVersionNumber() == null ? 0 : profile.getVersionNumber())
                .findFirst()
                .orElse(0) + 1;

        ResumeProfile profile = new ResumeProfile();
        profile.setResume(resume);
        profile.setResumeFileVersion(fileVersion);
        profile.setVersionNumber(nextVersion);
        profile.setProfileContentHash(hash(resumeText));
        profile.setExtractedAt(LocalDateTime.now());
        return profile;
    }

    private void registerPostCommitReplacement(
            ResumeFileVersion previousFileVersion,
            String previousFileUrl,
            Path newFinalPath
    ) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("A substituição do currículo exige uma transação ativa.");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                if (previousFileVersion != null) {
                    previousFileVersion.setState(ResumeFileVersion.State.DELETED);
                    fileVersionRepository.save(previousFileVersion);
                }
                if (previousFileUrl != null && !previousFileUrl.isBlank()) {
                    Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
                    Path previousPath = uploadPath.resolve(previousFileUrl).normalize();
                    if (!previousPath.startsWith(uploadPath)) {
                        throw new IllegalStateException("O caminho do PDF da versão anterior é inválido.");
                    }
                    try {
                        Files.deleteIfExists(previousPath);
                    } catch (IOException exception) {
                        throw new IllegalStateException("Não foi possível remover o PDF da versão anterior.", exception);
                    }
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
        ResumeFileVersion fileVersion = profile.getResumeFileVersion();
        return new ResumeProfileResponse(
                profile.getId(),
                profile.getResume() == null ? null : profile.getResume().getId(),
                profile.getVersionNumber(),
                fileVersion == null ? null : fileVersion.getFileName(),
                fileVersion == null ? null : fileVersion.getFileHash(),
                fileVersion == null ? null : fileVersion.getFileSize(),
                fileVersion == null ? null : fileVersion.getMimeType(),
                fileVersion == null || fileVersion.getState() == null ? null : fileVersion.getState().name(),
                fileVersion == null ? null : fileVersion.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
