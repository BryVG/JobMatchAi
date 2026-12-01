package com.jobmatch.api.jobmatch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GeminiGoogleSearchJobDiscoveryProvider implements JobDiscoveryProvider {

    private static final int MAX_CANDIDATES = 25;
    private static final Pattern JSON_BLOCK = Pattern.compile("(?is)```(?:json)?\\s*(\\{.*?\\}|\\[.*?\\])\\s*```");
    private static final Pattern ARRAY_PATTERN = Pattern.compile("(?s)\\{\\s*\\\"?opportunities\\\"?\\s*:");

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final boolean enabled;
    private final int configuredLimit;

    @Autowired
    public GeminiGoogleSearchJobDiscoveryProvider(
            ObjectMapper objectMapper,
            @Value("${GEMINI_API_KEY:}") String apiKey,
            @Value("${GEMINI_SEARCH_MODEL:gemini-2.5-flash}") String model,
            @Value("${GEMINI_SEARCH_ENABLED:false}") boolean enabled,
            @Value("${GEMINI_SEARCH_LIMIT:10}") int configuredLimit
    ) {
        this(RestClient.builder(), objectMapper, apiKey, model, enabled, configuredLimit);
    }

    GeminiGoogleSearchJobDiscoveryProvider(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            boolean enabled
    ) {
        this(restClientBuilder, objectMapper, apiKey, model, enabled, 10);
    }

    GeminiGoogleSearchJobDiscoveryProvider(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            boolean enabled,
            int configuredLimit
    ) {
        this.restClient = restClientBuilder.baseUrl("https://generativelanguage.googleapis.com").build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.enabled = enabled;
        this.configuredLimit = configuredLimit;
    }

    @Override
    public List<OpportunityCandidate> findCandidates(ResumeProfile profile) {
        if (!enabled) {
            return List.of();
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new JobDiscoveryConfigurationException("Defina GEMINI_API_KEY para usar a descoberta com Google Search.");
        }
        String role = profile.getTargetRole();
        if (role == null || role.isBlank()) {
            return List.of();
        }
        return findCandidates(profile, role, profile.getLocation(), 50, profile.getSeniority(),
                configuredLimit > 0 ? configuredLimit : 10);
    }

    @Override
    public List<OpportunityCandidate> findCandidates(ResumeProfile profile, JobDiscoveryRequest request) {
        Integer limit = request.limit();
        if (limit == null) {
            limit = 10;
        }
        limit = Math.min(limit, configuredLimit > 0 ? configuredLimit : 10);
        return findCandidates(
                profile,
                request.targetRole(),
                request.location(),
                request.radiusKm(),
                request.experienceLevel(),
                limit
        );
    }

    public List<OpportunityCandidate> findCandidates(
            ResumeProfile profile,
            String targetRole,
            String location,
            Integer radiusKm,
            String experienceLevel,
            Integer limit
    ) {
        if (!enabled) {
            return List.of();
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new JobDiscoveryConfigurationException("Defina GEMINI_API_KEY para usar a descoberta com Google Search.");
        }
        String prompt = createPrompt(targetRole, location, radiusKm, experienceLevel, limit);
        GenerateContentRequest request = new GenerateContentRequest(
                List.of(new Content(List.of(new Part(prompt)))),
                List.of(new Tool(Map.of()))
        );
        GenerateContentResponse response;
        try {
            response = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(request)
                    .retrieve()
                    .body(GenerateContentResponse.class);
        } catch (Exception exception) {
            throw new JobDiscoveryCommunicationException("Falha ao comunicar com a descoberta Gemini.", exception);
        }

        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            return List.of();
        }

        GeminiCandidate candidate = response.candidates().get(0);
        String text = getResponseText(candidate);
        List<OpportunityCandidate> candidates = parseOpportunities(text);
        candidates = relateGroundingUrls(candidates, candidate.groundingMetadata());

        Map<String, OpportunityCandidate> deduplicated = new LinkedHashMap<>();
        for (OpportunityCandidate opportunity : candidates) {
            if (isValidHttpsUrl(opportunity.originalUrl())) {
                deduplicated.putIfAbsent(normalizeUrl(opportunity.originalUrl()), opportunity);
            }
            if (deduplicated.size() >= (limit == null ? 10 : limit)) {
                break;
            }
        }
        return new ArrayList<>(deduplicated.values());
    }

    private String createPrompt(
            String targetRole,
            String location,
            Integer radiusKm,
            String experienceLevel,
            Integer limit
    ) {
        int resultLimit = limit == null ? 10 : Math.min(limit, 25);
        return """
                Encontre oportunidades profissionais individuais na internet.
                Cargo: %s
                Localização: %s
                Raio aproximado: %s km
                Nível priorizado: %s
                Limite máximo: %d

                Priorize páginas oficiais e portais confiáveis. Não apresente páginas genéricas de busca.
                Não invente dados ausentes e não invente URLs. Use somente links efetivamente encontrados.
                Não confirme que uma vaga está aberta apenas por aparecer em um resultado.
                Para cada vaga, retorne JSON com:
                {"opportunities":[{"title":"...","company":"...","location":"...","workMode":"REMOTO|HIBRIDO|PRESENCIAL","experienceLevel":"...","publicationDate":"...","description":"...","url":"...","source":"...","externalId":"...","verificationStatus":"OPEN|NEEDS_VERIFICATION"}]}
                Retorne também a resposta textual, pois as fontes oficiais serão fornecidas pelos metadados de grounding.
                """.formatted(
                PiiRedactor.redactField(targetRole),
                PiiRedactor.redactField(location),
                radiusKm == null ? "aproximado" : radiusKm,
                PiiRedactor.redactField(experienceLevel),
                resultLimit
        );
    }

    private List<OpportunityCandidate> parseOpportunities(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> candidates = new ArrayList<>();
        Matcher blockMatcher = JSON_BLOCK.matcher(text);
        while (blockMatcher.find()) {
            candidates.add(blockMatcher.group(1));
        }
        candidates.add(text);

        for (String candidateText : candidates) {
            try {
                int start = candidateText.indexOf('{');
                int end = candidateText.lastIndexOf('}');
                if (start >= 0 && end > start) {
                    candidateText = candidateText.substring(start, end + 1);
                }
                JsonNode root = objectMapper.readTree(candidateText.getBytes(StandardCharsets.UTF_8));
                JsonNode opportunities = root.findValue("opportunities");
                if (opportunities == null || !opportunities.isArray()) {
                    continue;
                }
                List<OpportunityCandidate> result = new ArrayList<>();
                for (JsonNode opportunity : opportunities) {
                    String url = text(opportunity, "url");
                    String title = text(opportunity, "title");
                    String company = text(opportunity, "company");
                    if (title.isBlank() || company.isBlank() || url.isBlank()) {
                        continue;
                    }
                    String description = text(opportunity, "description");
                    String source = text(opportunity, "source");
                    String location = text(opportunity, "location");
                    String workMode = text(opportunity, "workMode");
                    String experienceLevel = text(opportunity, "experienceLevel");
                    String publicationDate = text(opportunity, "publicationDate");
                    String externalId = text(opportunity, "externalId");
                    String verificationStatus = text(opportunity, "verificationStatus");
                    result.add(new OpportunityCandidate(
                            "gemini:" + UUID.nameUUIDFromBytes(normalizeUrl(url).getBytes(StandardCharsets.UTF_8)),
                            PiiRedactor.redactField(title),
                            PiiRedactor.redactField(company),
                            PiiRedactor.redactField(location),
                            normalizeWorkMode(workMode),
                            PiiRedactor.redactField(experienceLevel),
                            PiiRedactor.redactField(publicationDate),
                            PiiRedactor.redactField(description),
                            url.trim(),
                            PiiRedactor.redactField(source),
                            "GEMINI",
                            PiiRedactor.redactField(externalId),
                            "OPEN".equalsIgnoreCase(verificationStatus) ? "OPEN" : "NEEDS_VERIFICATION"
                    ));
                }
                if (!result.isEmpty()) {
                    return result;
                }
            } catch (Exception ignored) {
                // Try the next text representation.
            }
        }
        return List.of();
    }

    private List<OpportunityCandidate> relateGroundingUrls(List<OpportunityCandidate> candidates, GroundingMetadata metadata) {
        if (metadata == null || metadata.groundingChunks() == null || candidates.isEmpty()) {
            return candidates;
        }
        List<OpportunityCandidate> result = new ArrayList<>();
        for (OpportunityCandidate candidate : candidates) {
            String candidateUrl = normalizeUrl(candidate.originalUrl());
            GroundingChunk matched = null;
            for (GroundingChunk chunk : metadata.groundingChunks()) {
                if (chunk.web() == null || chunk.web().uri() == null) {
                    continue;
                }
                if (candidateUrl.equals(normalizeUrl(chunk.web().uri()))) {
                    matched = chunk;
                    break;
                }
            }
            if (matched != null) {
                String source = candidate.source();
                if (source == null || source.isBlank()) {
                    source = matched.web().title();
                }
                result.add(new OpportunityCandidate(
                        candidate.candidateId(),
                        candidate.title(),
                        candidate.company(),
                        candidate.location(),
                        candidate.workMode(),
                        candidate.experienceLevel(),
                        candidate.publicationDate(),
                        candidate.descriptionText(),
                        candidate.originalUrl(),
                        source,
                        "GEMINI",
                        candidate.externalId(),
                        candidate.verificationStatus()
                ));
            }
        }
        return result;
    }

    private String getResponseText(GeminiCandidate candidate) {
        if (candidate.content() == null || candidate.content().parts() == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (GeminiPart part : candidate.content().parts()) {
            if (part.text() != null) {
                text.append(part.text()).append('\n');
            }
        }
        return text.toString();
    }

    private String text(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return "";
        }
        return node.get(field).asText("");
    }

    private boolean isValidHttpsUrl(String url) {
        try {
            URI uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (Exception exception) {
            return false;
        }
    }

    private String normalizeUrl(String url) {
        try {
            URI uri = URI.create(url.trim());
            String normalized = uri.normalize().toString();
            int fragment = normalized.indexOf('#');
            if (fragment >= 0) {
                normalized = normalized.substring(0, fragment);
            }
            return normalized;
        } catch (Exception exception) {
            return url.trim();
        }
    }

    private String normalizeWorkMode(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.toUpperCase().replace("-", "_").trim();
        return switch (normalized) {
            case "REMOTE", "REMOTO" -> "REMOTO";
            case "HYBRID", "HIBRIDO", "HÍBRIDO" -> "HIBRIDO";
            case "ONSITE", "PRESENCIAL", "ON_SITE", "ON-SITE" -> "PRESENCIAL";
            default -> null;
        };
    }

    private record GenerateContentRequest(List<Content> contents, List<Tool> tools) {
    }

    private record Tool(Map<String, Object> google_search) {
    }

    private record Content(List<Part> parts) {
    }

    private record Part(String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GenerateContentResponse(List<GeminiCandidate> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeminiCandidate(GeminiContent content, GroundingMetadata groundingMetadata) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeminiContent(List<GeminiPart> parts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeminiPart(String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GroundingMetadata(List<GroundingChunk> groundingChunks) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GroundingChunk(GroundingWeb web) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GroundingWeb(String uri, String title) {
    }

    public boolean isEnabled() {
        return enabled;
    }
}
