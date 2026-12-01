package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeRepository;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class JobDiscoveryService {

    private static final int MAX_EVALUATED_JOBS = 25;

    private final ResumeProfileRepository profileRepository;
    private final DiscoveredJobRepository discoveredJobRepository;
    private final JobDiscoveryProvider provider;
    private final GeminiCompatibilityClient compatibilityClient;
    private ResumeRepository resumeRepository;
    private DiscoveredJobEvaluationRepository evaluationRepository;
    private OpportunityCompatibilityEvaluator compatibilityEvaluator;

    public JobDiscoveryService(
            ResumeProfileRepository profileRepository,
            DiscoveredJobRepository discoveredJobRepository,
            JobDiscoveryProvider provider,
            GeminiCompatibilityClient compatibilityClient
    ) {
        this.profileRepository = profileRepository;
        this.discoveredJobRepository = discoveredJobRepository;
        this.provider = provider;
        this.compatibilityClient = compatibilityClient;
    }

    @Autowired
    public JobDiscoveryService(
            ResumeProfileRepository profileRepository,
            DiscoveredJobRepository discoveredJobRepository,
            JobDiscoveryProvider provider,
            GeminiCompatibilityClient compatibilityClient,
            ResumeRepository resumeRepository,
            DiscoveredJobEvaluationRepository evaluationRepository,
            OpportunityCompatibilityEvaluator compatibilityEvaluator
    ) {
        this.profileRepository = profileRepository;
        this.discoveredJobRepository = discoveredJobRepository;
        this.provider = provider;
        this.compatibilityClient = compatibilityClient;
        this.resumeRepository = resumeRepository;
        this.evaluationRepository = evaluationRepository;
        this.compatibilityEvaluator = compatibilityEvaluator;
    }

    public List<DiscoveredJobResponse> discover() {
        ResumeProfile profile = profileRepository.findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(() -> new ResourceNotFoundException("Envie um currículo antes de buscar vagas."));
        if ((profile.getTargetRole() == null || profile.getTargetRole().isBlank())
                && profile.getSkills().isEmpty()) {
            throw new IllegalArgumentException("Complete o cargo-alvo ou as habilidades antes de buscar vagas.");
        }

        Map<String, OpportunityCandidate> uniqueCandidates = new LinkedHashMap<>();
        provider.findCandidates(profile).stream()
                .filter(this::isValidCandidate)
                .forEach(candidate -> uniqueCandidates.putIfAbsent(candidate.originalUrl(), candidate));
        List<OpportunityCandidate> candidates = uniqueCandidates.values().stream()
                .limit(MAX_EVALUATED_JOBS)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        Map<String, OpportunityCandidate> candidatesById = new HashMap<>();
        candidates.forEach(candidate -> candidatesById.put(candidate.candidateId(), candidate));
        List<GeminiCompatibilityClient.Evaluation> evaluations =
                compatibilityClient.evaluate(profile, candidates);
        List<DiscoveredJob> savedJobs = new ArrayList<>();

        for (GeminiCompatibilityClient.Evaluation evaluation : evaluations) {
            OpportunityCandidate candidate = candidatesById.get(evaluation.candidateId());
            DiscoveredJob job = discoveredJobRepository.findByOriginalUrl(candidate.originalUrl())
                    .orElseGet(DiscoveredJob::new);
            job.setTitle(candidate.title());
            job.setCompany(candidate.company());
            job.setOriginalUrl(candidate.originalUrl());
            job.setCompatibilityScore(evaluation.score());
            job.setJustification(evaluation.justification());
            if (job.getStatus() == null) {
                job.setStatus(ApplicationStatus.SALVA);
            }
            savedJobs.add(discoveredJobRepository.save(job));
        }
        return savedJobs.stream()
                .sorted(Comparator.comparing(DiscoveredJob::getCompatibilityScore).reversed())
                .map(this::toResponse)
                .toList();
    }

    public List<DiscoveredJobResponse> discover(JobDiscoveryRequest request) {
        if (resumeRepository == null || evaluationRepository == null) {
            throw new IllegalStateException("Serviço de avaliações versionadas não está configurado.");
        }
        Resume resume = resumeRepository.findByIdAndUserId(request.resumeId(), request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        ResumeProfile profile = resume.getCurrentProfile();
        if (profile == null) {
            throw new ResourceNotFoundException("O currículo selecionado ainda não possui uma versão atual processada.");
        }
        if (profile.getResume() == null || !resume.getId().equals(profile.getResume().getId())) {
            throw new IllegalStateException("A versão atual do currículo não pertence ao currículo selecionado.");
        }
        if (profile.getResumeFileVersion() == null
                || profile.getResumeFileVersion().getResume() == null
                || !resume.getId().equals(profile.getResumeFileVersion().getResume().getId())) {
            throw new IllegalStateException("O perfil atual não está associado ao PDF do currículo selecionado.");
        }

        Map<String, OpportunityCandidate> uniqueCandidates = new LinkedHashMap<>();
        provider.findCandidates(profile, request).stream()
                .filter(this::isValidCandidate)
                .forEach(candidate -> uniqueCandidates.putIfAbsent(normalizeUrl(candidate.originalUrl()), candidate));
        int limit = request.limit() == null ? 10 : request.limit();
        List<OpportunityCandidate> candidates = uniqueCandidates.values().stream()
                .limit(limit)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<OpportunityCompatibilityEvaluator.Target> targets = new ArrayList<>();
        for (OpportunityCandidate candidate : candidates) {
            DiscoveredJob job = getOrCreateDiscoveredJob(candidate);
            String opportunityHash = compatibilityEvaluator == null
                    ? opportunityContentHash(candidate)
                    : compatibilityEvaluator.opportunityHash(candidate);
            job.setOpportunityContentHash(opportunityHash);
            job = discoveredJobRepository.save(job);
            targets.add(new OpportunityCompatibilityEvaluator.Target(candidate, job));
        }

        if (compatibilityEvaluator != null) {
            compatibilityEvaluator.evaluateAndPersist(resume, profile, targets);
        }

        List<DiscoveredJobResponse> result = new ArrayList<>();
        for (OpportunityCandidate candidate : candidates) {
            String opportunityHash = compatibilityEvaluator == null
                    ? opportunityContentHash(candidate)
                    : compatibilityEvaluator.opportunityHash(candidate);
            DiscoveredJob job = discoveredJobRepository.findByOriginalUrl(normalizeUrl(candidate.originalUrl()))
                    .orElseThrow();
            DiscoveredJobEvaluation evaluation = evaluationRepository
                    .findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
                            job.getId(), profile.getId(), opportunityHash)
                    .orElse(null);
            result.add(toResponse(job, evaluation, profile));
        }
        result.sort(Comparator.comparing(DiscoveredJobResponse::compatibilityScore,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    public List<DiscoveredJobResponse> listJobs() {
        return discoveredJobRepository.findAllByOrderByCompatibilityScoreDescUpdatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DiscoveredJobResponse updateStatus(java.util.UUID id, ApplicationStatus status) {
        DiscoveredJob job = discoveredJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vaga descoberta não encontrada."));
        job.setStatus(status);
        return toResponse(discoveredJobRepository.save(job));
    }

    private boolean isValidCandidate(OpportunityCandidate candidate) {
        if (candidate == null || isBlank(candidate.candidateId()) || isBlank(candidate.title())
                || isBlank(candidate.company()) || isBlank(candidate.originalUrl())
                || candidate.title().length() > 250 || candidate.company().length() > 180
                || candidate.originalUrl().length() > 2048) {
            return false;
        }
        try {
            URI uri = URI.create(candidate.originalUrl());
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private DiscoveredJobResponse toResponse(DiscoveredJob job) {
        return new DiscoveredJobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany(),
                job.getOriginalUrl(),
                job.getCompatibilityScore(),
                job.getJustification(),
                job.getStatus(),
                job.getUpdatedAt()
        );
    }

    private DiscoveredJobResponse toResponse(
            DiscoveredJob job,
            DiscoveredJobEvaluation evaluation,
            ResumeProfile profile
    ) {
        Integer score = evaluation == null ? null : evaluation.getCompatibilityScore();
        String justification = evaluation == null ? null : evaluation.getJustification();
        String profileVersion = profile == null || profile.getVersionNumber() == null
                ? null
                : "v" + profile.getVersionNumber();
        return new DiscoveredJobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany(),
                job.getOriginalUrl(),
                score,
                justification,
                job.getStatus(),
                job.getUpdatedAt(),
                job.getLocation(),
                job.getWorkMode(),
                job.getExperienceLevel(),
                job.getSource(),
                job.getPublicationDate(),
                job.getVerificationStatus(),
                profile == null ? null : profile.getId(),
                profileVersion
        );
    }

    private DiscoveredJob getOrCreateDiscoveredJob(OpportunityCandidate candidate) {
        String url = normalizeUrl(candidate.originalUrl());
        DiscoveredJob job = discoveredJobRepository.findByOriginalUrl(url).orElseGet(DiscoveredJob::new);
        job.setTitle(candidate.title());
        job.setCompany(candidate.company());
        job.setOriginalUrl(url);
        job.setLocation(candidate.location());
        job.setWorkMode(candidate.workMode());
        job.setExperienceLevel(candidate.experienceLevel());
        job.setSource(candidate.source());
        job.setPublicationDate(candidate.publicationDate());
        job.setVerificationStatus(candidate.verificationStatus());
        job.setExternalId(candidate.externalId());
        job.setDescriptionSnippet(candidate.descriptionText());
        job.setOpportunityContentHash(opportunityContentHash(candidate));
        if (job.getStatus() == null) {
            job.setStatus(ApplicationStatus.SALVA);
        }
        if (job.getCompatibilityScore() == null) {
            job.setCompatibilityScore(0);
        }
        if (job.getJustification() == null) {
            job.setJustification("Avaliação ainda não disponível.");
        }
        return discoveredJobRepository.save(job);
    }

    private String opportunityContentHash(OpportunityCandidate candidate) {
        String value = String.join("|",
                normalize(candidate.title()),
                normalize(candidate.company()),
                normalize(candidate.location()),
                normalize(candidate.workMode()),
                normalize(candidate.experienceLevel()),
                normalize(candidate.publicationDate()),
                normalize(candidate.descriptionText()),
                normalize(candidate.source()),
                normalize(candidate.provider()),
                normalize(candidate.externalId()),
                normalize(candidate.verificationStatus())
        );
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hash = new StringBuilder();
            for (byte item : result) {
                hash.append(String.format("%02x", item));
            }
            return hash.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível calcular o hash da oportunidade.", exception);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ");
    }

    private String normalizeUrl(String url) {
        try {
            URI uri = URI.create(url.trim());
            String normalized = uri.normalize().toString();
            int fragment = normalized.indexOf('#');
            return fragment >= 0 ? normalized.substring(0, fragment) : normalized;
        } catch (Exception exception) {
            return url == null ? "" : url.trim();
        }
    }
}
