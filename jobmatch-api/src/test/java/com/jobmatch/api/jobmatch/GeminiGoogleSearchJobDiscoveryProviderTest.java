package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiGoogleSearchJobDiscoveryProviderTest {

    @Test
    void sendsNativeGoogleSearchToolAndParsesStructuredText() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.tools[0].google_search").exists())
                .andExpect(jsonPath("$.generationConfig").doesNotExist())
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"opportunities\\":[{\\"title\\":\\"Analista de Dados Júnior\\",\\"company\\":\\"Empresa Exemplo\\",\\"location\\":\\"Indaiatuba, SP\\",\\"workMode\\":\\"PRESENCIAL\\",\\"experienceLevel\\":\\"Júnior\\",\\"publicationDate\\":\\"2026-11-30\\",\\"description\\":\\"SQL e Power BI\\",\\"url\\":\\"https://example.com/jobs/123\\",\\"source\\":\\"Site da empresa\\",\\"verificationStatus\\":\\"NEEDS_VERIFICATION\\"}]}"}]},"groundingMetadata":{"groundingChunks":[{"web":{"uri":"https://example.com/jobs/123","title":"Vaga original"}}]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiGoogleSearchJobDiscoveryProvider provider = new GeminiGoogleSearchJobDiscoveryProvider(
                builder,
                JsonMapper.builder().build(),
                "test-key",
                "gemini-2.5-flash",
                true
        );
        List<OpportunityCandidate> candidates = provider.findCandidates(request());

        assertEquals(1, candidates.size());
        assertEquals("Analista de Dados Júnior", candidates.get(0).title());
        assertEquals("NEEDS_VERIFICATION", candidates.get(0).verificationStatus());
        server.verify();
    }

    @Test
    void missingKeyFailsExplicitlyWhenEnabled() {
        GeminiGoogleSearchJobDiscoveryProvider provider = new GeminiGoogleSearchJobDiscoveryProvider(
                RestClient.builder(),
                JsonMapper.builder().build(),
                "",
                "gemini-2.5-flash",
                true
        );
        assertThrows(JobDiscoveryConfigurationException.class, () -> provider.findCandidates(request()));
    }

    @Test
    void disabledProviderDoesNotCallGemini() {
        GeminiGoogleSearchJobDiscoveryProvider provider = new GeminiGoogleSearchJobDiscoveryProvider(
                RestClient.builder(),
                JsonMapper.builder().build(),
                "test-key",
                "gemini-2.5-flash",
                false
        );

        assertTrue(provider.findCandidates(request()).isEmpty());
    }

    private JobDiscoveryRequest request() {
        return new JobDiscoveryRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Analista de Dados",
                "Indaiatuba, SP",
                50,
                "Júnior",
                10
        );
    }
}
