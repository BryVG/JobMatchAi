package com.jobmatch.api.jobmatch;

import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeFileVersion;
import com.jobmatch.api.resume.ResumeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobDiscoveryServiceTest {

    private DiscoveredJobRepository discoveredJobRepository;
    private JobDiscoveryProvider provider;
    private ResumeRepository resumeRepository;
    private DiscoveredJobEvaluationRepository evaluationRepository;
    private OpportunityCompatibilityEvaluator compatibilityEvaluator;
    private JobDiscoveryService service;

    @BeforeEach
    void setUp() {
        discoveredJobRepository = mock(DiscoveredJobRepository.class);
        provider = mock(JobDiscoveryProvider.class);
        resumeRepository = mock(ResumeRepository.class);
        evaluationRepository = mock(DiscoveredJobEvaluationRepository.class);
        compatibilityEvaluator = mock(OpportunityCompatibilityEvaluator.class);
        service = new JobDiscoveryService(
                discoveredJobRepository,
                provider,
                resumeRepository,
                evaluationRepository,
                compatibilityEvaluator
        );
    }

    @Test
    void sendsOnlyUserProvidedSearchRequestToProvider() {
        UUID userId = UUID.randomUUID();
        UUID resumeId = UUID.randomUUID();
        JobDiscoveryRequest request = new JobDiscoveryRequest(
                userId, resumeId, "Biólogo", "Manaus", 25, "Sênior", 5
        );
        Resume resume = resumeWithCurrentProfile(resumeId);
        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(provider.findCandidates(request)).thenReturn(List.of());

        assertTrue(service.discover(request).isEmpty());

        verify(provider).findCandidates(request);
        verify(compatibilityEvaluator, never()).evaluateAndPersist(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyList()
        );
    }

    @Test
    void rejectsResumeThatDoesNotBelongToRequestedUser() {
        UUID userId = UUID.randomUUID();
        UUID resumeId = UUID.randomUUID();
        JobDiscoveryRequest request = new JobDiscoveryRequest(
                userId, resumeId, null, null, null, null, 10
        );
        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.empty());

        assertThrows(
                com.jobmatch.api.common.exception.ResourceNotFoundException.class,
                () -> service.discover(request)
        );
        verify(provider, never()).findCandidates(request);
    }

    private Resume resumeWithCurrentProfile(UUID resumeId) {
        Resume resume = new Resume();
        resume.setId(resumeId);

        ResumeProfile profile = new ResumeProfile();
        profile.setId(UUID.randomUUID());
        profile.setResume(resume);

        ResumeFileVersion fileVersion = new ResumeFileVersion();
        fileVersion.setResume(resume);
        profile.setResumeFileVersion(fileVersion);
        resume.setCurrentProfile(profile);
        return resume;
    }
}
