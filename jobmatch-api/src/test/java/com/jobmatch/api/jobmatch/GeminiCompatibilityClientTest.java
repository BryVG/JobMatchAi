package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiCompatibilityClientTest {

    @Test
    void sendsOnlyMinimizedProfileAndJobDataWithoutSearchGrounding() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.tools").doesNotExist())
                .andExpect(jsonPath("$.contents[0].parts[0].text").exists())
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"evaluations\\":[{\\"candidateId\\":\\"board:1\\",\\"score\\":91,\\"justification\\":\\"Stack compatível com os requisitos descritos.\\"}]}"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiCompatibilityClient client = new GeminiCompatibilityClient(
                builder,
                JsonMapper.builder().build(),
                "test-key",
                "gemini-3.5-flash-lite"
        );
        ResumeProfile profile = profile();
        JobDiscoveryProvider.Candidate candidate = new JobDiscoveryProvider.Candidate(
                "board:1",
                "Engenheiro de Software",
                "Empresa Exemplo",
                "Remoto",
                "https://boards.greenhouse.io/example/jobs/1",
                "Java, Spring e PostgreSQL. Contato: recrutamento@example.com"
        );

        List<GeminiCompatibilityClient.Evaluation> evaluations =
                client.evaluate(profile, List.of(candidate));

        assertEquals(1, evaluations.size());
        assertEquals(91, evaluations.get(0).score());
        assertEquals("board:1", evaluations.get(0).candidateId());
        server.verify();
    }

    @Test
    void rejectsScoresOutsideTheSupportedRange() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"evaluations\\":[{\\"candidateId\\":\\"board:1\\",\\"score\\":101,\\"justification\\":\\"Inválido\\"}]}"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiCompatibilityClient client = new GeminiCompatibilityClient(
                builder,
                JsonMapper.builder().build(),
                "test-key",
                "gemini-3.5-flash-lite"
        );

        assertThrows(IllegalStateException.class, () -> client.evaluate(
                profile(),
                List.of(new JobDiscoveryProvider.Candidate(
                        "board:1", "Cargo", "Empresa", "", "https://example.com/job", "Snippet"
                ))
        ));
        server.verify();
    }

    private ResumeProfile profile() {
        ResumeProfile profile = new ResumeProfile();
        profile.setTargetRole("Engenheiro de Software");
        profile.setSeniority("Pleno");
        profile.setSkills(List.of("Java", "Spring Boot"));
        profile.setLocation("São Paulo, SP");
        profile.setWorkMode("REMOTO");
        return profile;
    }
}
