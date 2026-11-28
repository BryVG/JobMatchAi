package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class JobMatchPersistenceTest {

    @Autowired
    private ResumeProfileRepository profileRepository;

    @Autowired
    private DiscoveredJobRepository discoveredJobRepository;

    @Test
    void persistsStructuredProfileAndOnlyJobMetadata() {
        ResumeProfile profile = new ResumeProfile();
        profile.setTargetRole("Analista de Dados");
        profile.setSeniority("Pleno");
        profile.setSkills(List.of("Python", "SQL"));
        profile.setLocation("São Paulo, SP");
        profile.setWorkMode("HIBRIDO");
        profileRepository.saveAndFlush(profile);

        DiscoveredJob job = new DiscoveredJob();
        job.setTitle("Analista de Dados");
        job.setCompany("Empresa Exemplo");
        job.setOriginalUrl("https://example.com/jobs/123");
        job.setCompatibilityScore(88);
        job.setJustification("Experiência e tecnologias alinhadas.");
        job.setStatus(ApplicationStatus.CANDIDATADA);
        discoveredJobRepository.saveAndFlush(job);

        ResumeProfile loadedProfile = profileRepository.findFirstByOrderByUpdatedAtDesc().orElseThrow();
        DiscoveredJob loadedJob = discoveredJobRepository.findByOriginalUrl(job.getOriginalUrl()).orElseThrow();

        assertEquals(List.of("Python", "SQL"), loadedProfile.getSkills());
        assertEquals(88, loadedJob.getCompatibilityScore());
        assertEquals(ApplicationStatus.CANDIDATADA, loadedJob.getStatus());
    }
}
