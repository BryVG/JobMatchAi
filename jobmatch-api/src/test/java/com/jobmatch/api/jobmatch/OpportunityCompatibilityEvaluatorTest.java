package com.jobmatch.api.jobmatch;

import com.jobmatch.api.resume.Resume;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OpportunityCompatibilityEvaluatorTest {

    @Test
    void urlChangeDoesNotChangeOpportunityHash() {
        GeminiCompatibilityClient client = mock(GeminiCompatibilityClient.class);
        DiscoveredJobEvaluationRepository repository = mock(DiscoveredJobEvaluationRepository.class);
        OpportunityCompatibilityEvaluator evaluator =
                new OpportunityCompatibilityEvaluator(client, repository);

        OpportunityCandidate first = opportunity("https://example.com/job/123");
        OpportunityCandidate second = opportunity("https://example.com/job/456");

        assertEquals(evaluator.opportunityHash(first), evaluator.opportunityHash(second));
    }

    @Test
    void existingEvaluationAvoidsNewGeminiCall() {
        GeminiCompatibilityClient client = mock(GeminiCompatibilityClient.class);
        DiscoveredJobEvaluationRepository repository = mock(DiscoveredJobEvaluationRepository.class);
        OpportunityCompatibilityEvaluator evaluator =
                new OpportunityCompatibilityEvaluator(client, repository);

        Resume resume = new Resume();
        resume.setExtractedText("Currículo integral");
        ResumeProfile profile = new ResumeProfile();
        profile.setId(java.util.UUID.randomUUID());
        DiscoveredJob job = new DiscoveredJob();
        job.setId(java.util.UUID.randomUUID());
        OpportunityCandidate candidate = opportunity("https://example.com/job/123");

        DiscoveredJobEvaluation existing = new DiscoveredJobEvaluation();
        existing.setCompatibilityScore(88);
        existing.setJustification("Compatível.");
        String hash = evaluator.opportunityHash(candidate);
        when(repository.findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
                job.getId(), profile.getId(), hash
        )).thenReturn(Optional.of(existing));

        evaluator.evaluateAndPersist(
                resume,
                profile,
                List.of(new OpportunityCompatibilityEvaluator.Target(candidate, job))
        );

        verify(client, never()).evaluate(any(String.class), any());
    }

    private OpportunityCandidate opportunity(String url) {
        return new OpportunityCandidate(
                "opportunity:1",
                "Analista de Dados",
                "Empresa",
                "Indaiatuba, SP",
                "PRESENCIAL",
                "Júnior",
                "2026-12-01",
                "Experiência em SQL e Power BI.",
                url,
                "Empresa",
                "GEMINI",
                "123",
                "NEEDS_VERIFICATION"
        );
    }
}
