package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class JobDiscoveryService {

    private static final int MAX_EVALUATED_JOBS = 25;

    private final DiscoveredJobRepository discoveredJobRepository;
    private final JobDiscoveryProvider provider;
    private final ResumeRepository resumeRepository;
    private final DiscoveredJobEvaluationRepository evaluationRepository;
    private final OpportunityCompatibilityEvaluator compatibilityEvaluator;

    public JobDiscoveryService(
            DiscoveredJobRepository discoveredJobRepository,
            JobDiscoveryProvider provider,
            ResumeRepository resumeRepository,
            DiscoveredJobEvaluationRepository evaluationRepository,
            OpportunityCompatibilityEvaluator compatibilityEvaluator
    ) {
        this.discoveredJobRepository = discoveredJobRepository;
        this.provider = provider;
        this.resumeRepository = resumeRepository;
        this.evaluationRepository = evaluationRepository;
        this.compatibilityEvaluator = compatibilityEvaluator;
    }

    @Transactional
    public List<DiscoveredJobResponse> discover(JobDiscoveryRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Os filtros da pesquisa e o currículo são obrigatórios.");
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
        provider.findCandidates(request).stream()
                .filter(this::isValidCandidate)
                .forEach(candidate -> uniqueCandidates.putIfAbsent(normalizeUrl(candidate.originalUrl()), candidate));
        int limit = request.limit() == null ? 10 : Math.min(request.limit(), MAX_EVALUATED_JOBS);
        List<OpportunityCandidate> candidates = uniqueCandidates.values().stream()
                .limit(limit)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<OpportunityCompatibilityEvaluator.Target> targets = new ArrayList<>();
        for (OpportunityCandidate candidate : candidates) {
            DiscoveredJob job = getOrCreateDiscoveredJob(candidate);
            job.setOpportunityContentHash(compatibilityEvaluator.opportunityHash(candidate));
            job = discoveredJobRepository.save(job);
            targets.add(new OpportunityCompatibilityEvaluator.Target(candidate, job));
        }

        compatibilityEvaluator.evaluateAndPersist(resume, profile, targets);

        List<DiscoveredJobResponse> result = new ArrayList<>();
        for (OpportunityCandidate candidate : candidates) {
            String opportunityHash = compatibilityEvaluator.opportunityHash(candidate);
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

    @Transactional(readOnly = true)
    public List<DiscoveredJobResponse> listResumeEvaluations(UUID resumeId, UUID userId) {
        resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado para o usuário informado."));
        return evaluationRepository.findByResumeProfile_Resume_IdOrderByAnalyzedAtDesc(resumeId)
                .stream()
                .map(evaluation -> toResponse(
                        evaluation.getDiscoveredJob(),
                        evaluation,
                        evaluation.getResumeProfile()
                ))
                .toList();
    }

    public List<DiscoveredJobResponse> listJobs() {
        return discoveredJobRepository.findAllByOrderByCompatibilityScoreDescUpdatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DiscoveredJobResponse updateStatus(UUID id, ApplicationStatus status) {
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
        boolean hasStructuredEvaluation = evaluation != null && evaluation.getEvaluationContractVersion() != null;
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
                profileVersion,
                evaluation == null ? null : evaluation.getSummary(),
                hasStructuredEvaluation ? evaluation.getMatchedRequirements() : null,
                hasStructuredEvaluation ? evaluation.getMissingRequirements() : null,
                hasStructuredEvaluation ? evaluation.getStrengths() : null,
                hasStructuredEvaluation ? evaluation.getGaps() : null,
                evaluation == null ? null : evaluation.getRecommendation()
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
        job.setOpportunityContentHash(compatibilityEvaluator.opportunityHash(candidate));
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
