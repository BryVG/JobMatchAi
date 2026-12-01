package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobDiscoveryServiceTest {

    private ResumeProfileRepository profileRepository;
    private DiscoveredJobRepository discoveredJobRepository;
    private JobDiscoveryProvider provider;
    private GeminiCompatibilityClient compatibilityClient;
    private JobDiscoveryService service;

    @BeforeEach
    void setUp() {
        profileRepository = mock(ResumeProfileRepository.class);
        discoveredJobRepository = mock(DiscoveredJobRepository.class);
        provider = mock(JobDiscoveryProvider.class);
        compatibilityClient = mock(GeminiCompatibilityClient.class);
        service = new JobDiscoveryService(
                profileRepository,
                discoveredJobRepository,
                provider,
                compatibilityClient
        );
    }

    @Test
    void persistsOnlyOpportunityMetadataAndReturnsScoreOrder() {
        ResumeProfile profile = profile();
        when(profileRepository.findFirstByOrderByUpdatedAtDesc()).thenReturn(Optional.of(profile));
        OpportunityCandidate lower = candidate("board:1", "https://example.com/1");
        OpportunityCandidate higher = candidate("board:2", "https://example.com/2");
        when(provider.findCandidates(profile)).thenReturn(List.of(lower, higher));
        when(compatibilityClient.evaluate(profile, List.of(lower, higher))).thenReturn(List.of(
                new GeminiCompatibilityClient.Evaluation("board:1", 72, "Compatibilidade parcial."),
                new GeminiCompatibilityClient.Evaluation("board:2", 94, "Experiência e stack alinhadas.")
        ));
        when(discoveredJobRepository.findByOriginalUrl(any())).thenReturn(Optional.empty());
        when(discoveredJobRepository.save(any(DiscoveredJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<DiscoveredJobResponse> result = service.discover();

        assertEquals(2, result.size());
        assertEquals(94, result.get(0).compatibilityScore());
        assertEquals(ApplicationStatus.SALVA, result.get(0).status());
        verify(discoveredJobRepository, times(2)).save(any(DiscoveredJob.class));
    }

    @Test
    void ignoresNonHttpsProviderLinksBeforeCallingGemini() {
        ResumeProfile profile = profile();
        when(profileRepository.findFirstByOrderByUpdatedAtDesc()).thenReturn(Optional.of(profile));
        when(provider.findCandidates(profile)).thenReturn(List.of(
                new OpportunityCandidate("board:1", "Cargo", "Empresa", "", "http://example.com/job", "Snippet")
        ));

        assertTrue(service.discover().isEmpty());
        verify(compatibilityClient, never()).evaluate(any(ResumeProfile.class), anyList());
        verify(discoveredJobRepository, never()).save(any(DiscoveredJob.class));
    }

    private ResumeProfile profile() {
        ResumeProfile profile = new ResumeProfile();
        profile.setTargetRole("Engenheiro de Software");
        profile.setSkills(List.of("Java"));
        return profile;
    }

    private OpportunityCandidate candidate(String id, String url) {
        return new OpportunityCandidate(id, "Backend Engineer", "Empresa", "Remoto", url, "Java e Spring.");
    }
}
