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
    void evaluatesFullResumeAndOpportunityTextIntoStructuredContract() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.tools").doesNotExist())
                .andExpect(jsonPath("$.contents[0].parts[0].text").value(
                        org.hamcrest.Matchers.containsString("Experiência contábil em auditoria")
                ))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value(
                        org.hamcrest.Matchers.containsString("Revisão de demonstrações financeiras")
                ))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"evaluations\\":[{\\"candidateId\\":\\"board:1\\",\\"compatibilityScore\\":91,\\"summary\\":\\"Experiência compatível com auditoria.\\",\\"matchedRequirements\\":[\\"Auditoria\\"],\\"missingRequirements\\":[],\\"strengths\\":[\\"Experiência contábil\\"],\\"gaps\\":[],\\"recommendation\\":\\"RECOMMENDED\\"}]}"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        GeminiCompatibilityClient client = new GeminiCompatibilityClient(
                builder,
                JsonMapper.builder().build(),
                "test-key",
                "gemini-3.5-flash-lite"
        );
        OpportunityCandidate candidate = new OpportunityCandidate(
                "board:1",
                "Contador",
                "Empresa Exemplo",
                "São Paulo",
                "https://boards.greenhouse.io/example/jobs/1",
                "Revisão de demonstrações financeiras"
        );

        List<GeminiCompatibilityClient.Evaluation> evaluations =
                client.evaluate("Experiência contábil em auditoria", List.of(candidate));

        assertEquals(1, evaluations.size());
        assertEquals(91, evaluations.get(0).compatibilityScore());
        assertEquals(List.of("Auditoria"), evaluations.get(0).matchedRequirements());
        assertEquals("RECOMMENDED", evaluations.get(0).recommendation());
        server.verify();
    }

    @Test
    void rejectsScoresOutsideTheSupportedRange() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess(response(101), MediaType.APPLICATION_JSON));

        GeminiCompatibilityClient client = client(builder);

        assertThrows(IllegalStateException.class, () -> client.evaluate(
                "Currículo integral",
                List.of(candidate())
        ));
        server.verify();
    }

    @Test
    void rejectsMissingStructuredFields() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"evaluations\\":[{\\"candidateId\\":\\"board:1\\",\\"compatibilityScore\\":70,\\"summary\\":\\"Resumo\\",\\"matchedRequirements\\":[],\\"missingRequirements\\":[],\\"strengths\\":[],\\"recommendation\\":\\"CONSIDER\\"}]}"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(IllegalStateException.class, () -> client(builder).evaluate(
                "Currículo integral",
                List.of(candidate())
        ));
        server.verify();
    }

    private GeminiCompatibilityClient client(RestClient.Builder builder) {
        return new GeminiCompatibilityClient(
                builder,
                JsonMapper.builder().build(),
                "test-key",
                "gemini-3.5-flash-lite"
        );
    }

    private OpportunityCandidate candidate() {
        return new OpportunityCandidate(
                "board:1",
                "Cargo",
                "Empresa",
                "",
                "https://example.com/job",
                "Descrição"
        );
    }

    private String response(int score) {
        return """
                {"candidates":[{"content":{"parts":[{"text":"{\\"evaluations\\":[{\\"candidateId\\":\\"board:1\\",\\"compatibilityScore\\":%d,\\"summary\\":\\"Resumo\\",\\"matchedRequirements\\":[],\\"missingRequirements\\":[],\\"strengths\\":[],\\"gaps\\":[],\\"recommendation\\":\\"CONSIDER\\"}]}"}]}}]}
                """.formatted(score);
    }
}
