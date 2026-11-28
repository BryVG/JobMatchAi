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

@Service
public class JobDiscoveryService {

    private static final int MAX_EVALUATED_JOBS = 25;

    private final ResumeProfileRepository profileRepository;
    private final DiscoveredJobRepository discoveredJobRepository;
    private final JobDiscoveryProvider provider;
    private final GeminiCompatibilityClient compatibilityClient;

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

    public List<DiscoveredJobResponse> discover() {
        ResumeProfile profile = profileRepository.findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(() -> new ResourceNotFoundException("Envie um currículo antes de buscar vagas."));
        if ((profile.getTargetRole() == null || profile.getTargetRole().isBlank())
                && profile.getSkills().isEmpty()) {
            throw new IllegalArgumentException("Complete o cargo-alvo ou as habilidades antes de buscar vagas.");
        }

        Map<String, JobDiscoveryProvider.Candidate> uniqueCandidates = new LinkedHashMap<>();
        provider.findCandidates(profile).stream()
                .filter(this::isValidCandidate)
                .forEach(candidate -> uniqueCandidates.putIfAbsent(candidate.originalUrl(), candidate));
        List<JobDiscoveryProvider.Candidate> candidates = uniqueCandidates.values().stream()
                .limit(MAX_EVALUATED_JOBS)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        Map<String, JobDiscoveryProvider.Candidate> candidatesById = new HashMap<>();
        candidates.forEach(candidate -> candidatesById.put(candidate.candidateId(), candidate));
        List<GeminiCompatibilityClient.Evaluation> evaluations =
                compatibilityClient.evaluate(profile, candidates);
        List<DiscoveredJob> savedJobs = new ArrayList<>();

        for (GeminiCompatibilityClient.Evaluation evaluation : evaluations) {
            JobDiscoveryProvider.Candidate candidate = candidatesById.get(evaluation.candidateId());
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

    private boolean isValidCandidate(JobDiscoveryProvider.Candidate candidate) {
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
}
