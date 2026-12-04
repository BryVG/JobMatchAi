package com.jobmatch.api.jobmatch;

import com.jobmatch.api.resume.Resume;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentCaptor.forClass;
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

    @Test
    void hashesTheSameRedactedResumeTextPassedToGemini() {
        GeminiCompatibilityClient client = mock(GeminiCompatibilityClient.class);
        DiscoveredJobEvaluationRepository repository = mock(DiscoveredJobEvaluationRepository.class);
        OpportunityCompatibilityEvaluator evaluator =
                new OpportunityCompatibilityEvaluator(client, repository);

        String originalText = "Nome: Ana Silva\nExperiência profissional em auditoria financeira.";
        Resume resume = new Resume();
        resume.setExtractedText(originalText);
        ResumeProfile profile = new ResumeProfile();
        profile.setId(UUID.randomUUID());
        DiscoveredJob job = new DiscoveredJob();
        job.setId(UUID.randomUUID());
        OpportunityCandidate candidate = opportunity("https://example.com/job/789");
        when(repository.findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
                eq(job.getId()), eq(profile.getId()), any()
        )).thenReturn(Optional.empty());
        when(repository.save(any(DiscoveredJobEvaluation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(client.evaluate(any(String.class), any())).thenReturn(List.of(
                new GeminiCompatibilityClient.Evaluation(
                        candidate.candidateId(),
                        85,
                        "Experiência relevante.",
                        List.of("Auditoria"),
                        List.of(),
                        List.of("Experiência financeira"),
                        List.of(),
                        "RECOMMENDED"
                )
        ));

        evaluator.evaluateAndPersist(
                resume,
                profile,
                List.of(new OpportunityCompatibilityEvaluator.Target(candidate, job))
        );

        org.mockito.ArgumentCaptor<DiscoveredJobEvaluation> evaluationCaptor =
                forClass(DiscoveredJobEvaluation.class);
        verify(repository).save(evaluationCaptor.capture());
        verify(client).evaluate(eq(PiiRedactor.redact(originalText)), eq(List.of(candidate)));
        assertEquals(evaluator.profileHash(originalText), evaluationCaptor.getValue().getProfileContentHash());
    }

    @Test
    void failedGeminiEvaluationDoesNotPersistAnInvalidResult() {
        GeminiCompatibilityClient client = mock(GeminiCompatibilityClient.class);
        DiscoveredJobEvaluationRepository repository = mock(DiscoveredJobEvaluationRepository.class);
        OpportunityCompatibilityEvaluator evaluator =
                new OpportunityCompatibilityEvaluator(client, repository);
        Resume resume = new Resume();
        resume.setExtractedText("Experiência profissional.");
        ResumeProfile profile = new ResumeProfile();
        profile.setId(UUID.randomUUID());
        DiscoveredJob job = new DiscoveredJob();
        job.setId(UUID.randomUUID());
        OpportunityCandidate candidate = opportunity("https://example.com/job/321");
        when(repository.findByDiscoveredJobIdAndResumeProfileIdAndOpportunityContentHash(
                eq(job.getId()), eq(profile.getId()), any()
        )).thenReturn(Optional.empty());
        when(client.evaluate(any(String.class), any()))
                .thenThrow(new IllegalStateException("Resposta inválida do Gemini."));

        assertThrows(IllegalStateException.class, () -> evaluator.evaluateAndPersist(
                resume,
                profile,
                List.of(new OpportunityCompatibilityEvaluator.Target(candidate, job))
        ));

        verify(repository, never()).save(any(DiscoveredJobEvaluation.class));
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
