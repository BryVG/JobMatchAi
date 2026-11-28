package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class ResumeProfileService {

    private static final long MAX_PDF_SIZE = 1024L * 1024L;
    private static final int MAX_TEXT_LENGTH = 100_000;
    private static final int MAX_SKILLS = 40;

    private final ResumeProfileRepository profileRepository;
    private final ResumeProfileExtractor profileExtractor = new ResumeProfileExtractor();

    public ResumeProfileService(ResumeProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public ResumeProfileResponse extractAndSave(MultipartFile file, String text) {
        String resumeText = getResumeText(file, text);
        if (resumeText.isBlank()) {
            throw new IllegalArgumentException("Não foi possível extrair texto. PDFs digitalizados sem camada de texto não são suportados.");
        }

        ResumeProfileExtractor.ProfileFields fields = profileExtractor.extract(resumeText);
        ResumeProfile profile = profileRepository.findFirstByOrderByUpdatedAtDesc()
                .orElseGet(ResumeProfile::new);
        profile.setTargetRole(fields.targetRole());
        profile.setSeniority(fields.seniority());
        profile.setSkills(fields.skills().stream().limit(MAX_SKILLS).toList());
        profile.setLocation(fields.location());
        profile.setWorkMode(fields.workMode());
        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public ResumeProfileResponse getProfile() {
        return profileRepository.findFirstByOrderByUpdatedAtDesc()
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Ainda não há perfil de currículo cadastrado."));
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

    private ResumeProfileResponse toResponse(ResumeProfile profile) {
        return new ResumeProfileResponse(
                profile.getId(),
                profile.getTargetRole(),
                profile.getSeniority(),
                List.copyOf(profile.getSkills()),
                profile.getLocation(),
                profile.getWorkMode(),
                profile.getUpdatedAt()
        );
    }
}
