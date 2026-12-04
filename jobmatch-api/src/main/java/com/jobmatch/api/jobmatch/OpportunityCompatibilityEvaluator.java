package com.jobmatch.api.jobmatch;

import com.jobmatch.api.resume.Resume;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpportunityCompatibilityEvaluator {

    private final GeminiCompatibilityClient geminiClient;
    private final DiscoveredJobEvaluationRepository evaluationRepository;

    public OpportunityCompatibilityEvaluator(
            GeminiCompatibilityClient geminiClient,
            DiscoveredJobEvaluationRepository evaluationRepository
    ) {
        this.geminiClient = geminiClient;
        this.evaluationRepository = evaluationRepository;
    }

    public Map<String, DiscoveredJobEvaluation> evaluateAndPersist(
            Resume resume,
            ResumeProfile profile,
            List<Target> targets
    ) {
        Map<String, DiscoveredJobEvaluation> result = new LinkedHashMap<>();
        List<Target> toEvaluate = new ArrayList<>();

        for (Target target : targets) {
            String opportunityHash = opportunityHash(target.candidate());
            DiscoveredJobEvaluation existing = evaluationRepository
                    .findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
                            target.job().getId(),
                            profile.getId(),
                            opportunityHash
                    )
                    .orElse(null);
            if (existing != null) {
                result.put(target.candidate().candidateId(), existing);
            } else {
                toEvaluate.add(target);
            }
        }

        if (!toEvaluate.isEmpty()) {
            if (resume.getExtractedText() == null || resume.getExtractedText().isBlank()) {
                throw new IllegalArgumentException("O texto integral do currículo atual não está disponível.");
            }
            String evaluationResumeText = PiiRedactor.redact(resume.getExtractedText());
            if (evaluationResumeText.isBlank()) {
                throw new IllegalArgumentException("O texto do currículo não contém conteúdo avaliável.");
            }
            String profileHash = sha256(evaluationResumeText);
            List<OpportunityCandidate> candidates = toEvaluate.stream()
                    .map(Target::candidate)
                    .toList();
            List<GeminiCompatibilityClient.Evaluation> evaluations =
                    geminiClient.evaluate(evaluationResumeText, candidates);
            Map<String, Target> targetsById = new LinkedHashMap<>();
            toEvaluate.forEach(target -> targetsById.put(target.candidate().candidateId(), target));

            for (GeminiCompatibilityClient.Evaluation evaluation : evaluations) {
                Target target = targetsById.get(evaluation.candidateId());
                if (target == null) {
                    continue;
                }
                String opportunityHash = opportunityHash(target.candidate());
                DiscoveredJobEvaluation persisted = evaluationRepository
                        .findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
                                target.job().getId(),
                                profile.getId(),
                                opportunityHash
                        )
                        .orElseGet(DiscoveredJobEvaluation::new);
                persisted.setDiscoveredJob(target.job());
                persisted.setResumeProfile(profile);
                persisted.setCompatibilityScore(evaluation.compatibilityScore());
                persisted.setJustification(evaluation.summary());
                persisted.setSummary(evaluation.summary());
                persisted.setMatchedRequirements(evaluation.matchedRequirements());
                persisted.setMissingRequirements(evaluation.missingRequirements());
                persisted.setStrengths(evaluation.strengths());
                persisted.setGaps(evaluation.gaps());
                persisted.setRecommendation(evaluation.recommendation());
                persisted.setEvaluationContractVersion(1);
                persisted.setProfileContentHash(profileHash);
                persisted.setOpportunityContentHash(opportunityHash);
                persisted.setModel(geminiClient.getModel());
                if (persisted.getAnalyzedAt() == null) {
                    persisted.setAnalyzedAt(LocalDateTime.now());
                } else {
                    persisted.setAnalyzedAt(persisted.getAnalyzedAt());
                }
                persisted = evaluationRepository.save(persisted);
                result.put(target.candidate().candidateId(), persisted);
            }
        }
        return result;
    }

    public String opportunityHash(OpportunityCandidate candidate) {
        String value = String.join("|",
                normalize(PiiRedactor.redactField(candidate.title())),
                normalize(PiiRedactor.redactField(candidate.company())),
                normalize(PiiRedactor.redactField(candidate.location())),
                normalize(PiiRedactor.redactField(candidate.workMode())),
                normalize(PiiRedactor.redactField(candidate.experienceLevel())),
                normalize(PiiRedactor.redactField(candidate.publicationDate())),
                java.util.Objects.toString(PiiRedactor.redact(candidate.descriptionText()), ""),
                normalize(PiiRedactor.redactField(candidate.source())),
                normalize(PiiRedactor.redactField(candidate.provider())),
                normalize(PiiRedactor.redactField(candidate.externalId())),
                normalize(PiiRedactor.redactField(candidate.verificationStatus()))
        );
        return sha256(value);
    }

    public String profileHash(String resumeText) {
        return sha256(PiiRedactor.redact(resumeText));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ");
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hash = new StringBuilder();
            for (byte item : result) {
                hash.append(String.format("%02x", item));
            }
            return hash.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível calcular o hash.", exception);
        }
    }

    public record Target(OpportunityCandidate candidate, DiscoveredJob job) {
    }
}
