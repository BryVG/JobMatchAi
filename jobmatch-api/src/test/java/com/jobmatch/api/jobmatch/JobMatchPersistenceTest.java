package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeFileVersion;
import com.jobmatch.api.resume.ResumeFileVersionRepository;
import com.jobmatch.api.resume.ResumeRepository;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class JobMatchPersistenceTest {

    @Autowired
    private ResumeProfileRepository profileRepository;

    @Autowired
    private DiscoveredJobRepository discoveredJobRepository;

    @Autowired
    private DiscoveredJobEvaluationRepository evaluationRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ResumeFileVersionRepository fileVersionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void persistsVersionIdentityAndStructuredEvaluation() {
        User user = new User();
        user.setName("Evaluation history user");
        user.setEmail(UUID.randomUUID() + "@example.test");
        user = userRepository.saveAndFlush(user);

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setFileName("resume.pdf");
        resume.setFileUrl("current.pdf");
        resume.setExtractedText("Current resume text");
        resume = resumeRepository.saveAndFlush(resume);

        ResumeFileVersion fileVersion = new ResumeFileVersion();
        fileVersion.setResume(resume);
        fileVersion.setFileName("resume.pdf");
        fileVersion.setFileUrl("current.pdf");
        fileVersion.setFileHash("c".repeat(64));
        fileVersion.setFileSize(1L);
        fileVersion.setMimeType("application/pdf");
        fileVersionRepository.saveAndFlush(fileVersion);

        ResumeProfile profile = new ResumeProfile();
        profile.setResume(resume);
        profile.setResumeFileVersion(fileVersion);
        profile.setVersionNumber(1);
        profile.setProfileContentHash("d".repeat(64));
        profileRepository.saveAndFlush(profile);
        resume.setCurrentProfile(profile);
        resumeRepository.saveAndFlush(resume);

        DiscoveredJob job = new DiscoveredJob();
        job.setTitle("Analista de Dados");
        job.setCompany("Empresa Exemplo");
        job.setOriginalUrl("https://example.com/jobs/123");
        job.setCompatibilityScore(88);
        job.setJustification("Experiência e tecnologias alinhadas.");
        job.setStatus(ApplicationStatus.CANDIDATADA);
        discoveredJobRepository.saveAndFlush(job);

        DiscoveredJobEvaluation evaluation = new DiscoveredJobEvaluation();
        evaluation.setDiscoveredJob(job);
        evaluation.setResumeProfile(profile);
        evaluation.setCompatibilityScore(88);
        evaluation.setJustification("Experiência alinhada.");
        evaluation.setSummary("Experiência alinhada.");
        evaluation.setMatchedRequirements(List.of("Auditoria"));
        evaluation.setMissingRequirements(List.of());
        evaluation.setStrengths(List.of("Experiência contábil"));
        evaluation.setGaps(List.of());
        evaluation.setRecommendation("RECOMMENDED");
        evaluation.setEvaluationContractVersion(1);
        evaluation.setOpportunityContentHash("a".repeat(64));
        evaluation.setProfileContentHash("b".repeat(64));
        evaluation.setModel("gemini-test");
        evaluation.setAnalyzedAt(LocalDateTime.now());
        evaluationRepository.saveAndFlush(evaluation);

        DiscoveredJob loadedJob = discoveredJobRepository.findByOriginalUrl(job.getOriginalUrl()).orElseThrow();
        DiscoveredJobEvaluation loadedEvaluation = evaluationRepository.findById(evaluation.getId()).orElseThrow();

        assertEquals(88, loadedJob.getCompatibilityScore());
        assertEquals(ApplicationStatus.CANDIDATADA, loadedJob.getStatus());
        assertEquals(profile.getId(), loadedEvaluation.getResumeProfile().getId());
        assertEquals(List.of("Auditoria"), loadedEvaluation.getMatchedRequirements());
        assertEquals("RECOMMENDED", loadedEvaluation.getRecommendation());
        assertEquals(1, loadedEvaluation.getEvaluationContractVersion());

        DiscoveredJobEvaluation legacyEvaluation = new DiscoveredJobEvaluation();
        legacyEvaluation.setDiscoveredJob(job);
        legacyEvaluation.setResumeProfile(profile);
        legacyEvaluation.setCompatibilityScore(74);
        legacyEvaluation.setJustification("Avaliação histórica.");
        legacyEvaluation.setOpportunityContentHash("e".repeat(64));
        legacyEvaluation.setAnalyzedAt(LocalDateTime.now().minusDays(1));
        evaluationRepository.saveAndFlush(legacyEvaluation);

        List<DiscoveredJobEvaluation> history =
                evaluationRepository.findByResumeProfile_Resume_IdOrderByAnalyzedAtDesc(resume.getId());
        assertEquals(2, history.size());
        DiscoveredJobEvaluation loadedLegacy = history.stream()
                .filter(item -> item.getEvaluationContractVersion() == null)
                .findFirst()
                .orElseThrow();
        assertEquals(74, loadedLegacy.getCompatibilityScore());
        assertEquals("Avaliação histórica.", loadedLegacy.getJustification());
        assertEquals(null, loadedLegacy.getSummary());
        assertEquals(List.of(), loadedLegacy.getMatchedRequirements());
    }
}
