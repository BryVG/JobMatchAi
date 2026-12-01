package com.jobmatch.api.jobmatch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class GreenhouseJobDiscoveryProvider implements JobDiscoveryProvider {

    private static final int MAX_CANDIDATES = 50;
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern SCRIPT_BLOCK = Pattern.compile("(?is)<(script|style)[^>]*>.*?</\\1>");

    private final RestClient restClient;
    private final String configuredBoards;
    private final boolean enabled;
    private final int configuredLimit;

    @Autowired
    public GreenhouseJobDiscoveryProvider(
            @Value("${JOBMATCH_GREENHOUSE_BOARDS:}") String configuredBoards,
            @Value("${JOBMATCH_GREENHOUSE_ENABLED:true}") boolean enabled,
            @Value("${JOBMATCH_GREENHOUSE_LIMIT:10}") int configuredLimit
    ) {
        this(RestClient.builder(), configuredBoards, enabled, configuredLimit);
    }

    GreenhouseJobDiscoveryProvider(RestClient.Builder restClientBuilder, String configuredBoards) {
        this(restClientBuilder, configuredBoards, true, 10);
    }

    GreenhouseJobDiscoveryProvider(RestClient.Builder restClientBuilder, String configuredBoards, boolean enabled) {
        this(restClientBuilder, configuredBoards, enabled, 10);
    }

    GreenhouseJobDiscoveryProvider(
            RestClient.Builder restClientBuilder,
            String configuredBoards,
            boolean enabled,
            int configuredLimit
    ) {
        this.restClient = restClientBuilder.baseUrl("https://boards-api.greenhouse.io").build();
        this.configuredBoards = configuredBoards;
        this.enabled = enabled;
        this.configuredLimit = configuredLimit;
    }

    @Override
    public List<OpportunityCandidate> findCandidates(ResumeProfile profile) {
        return findCandidates(profile, null);
    }

    @Override
    public List<OpportunityCandidate> findCandidates(ResumeProfile profile, JobDiscoveryRequest request) {
        if (!enabled) {
            return List.of();
        }
        List<Board> boards = parseBoards();
        List<OpportunityCandidate> candidates = new ArrayList<>();
        int limit = configuredLimit > 0 ? configuredLimit : 10;
        if (request != null && request.limit() != null) {
            limit = Math.min(limit, request.limit());
        }

        for (Board board : boards) {
            BoardJobsResponse response = restClient.get()
                    .uri("/v1/boards/{token}/jobs?content=true", board.token())
                    .retrieve()
                    .body(BoardJobsResponse.class);
            if (response == null || response.jobs() == null) {
                continue;
            }

            for (GreenhouseJob job : response.jobs()) {
                if (job.id() == null || isBlank(job.title()) || isBlank(job.absoluteUrl())) {
                    continue;
                }
                candidates.add(new OpportunityCandidate(
                        board.token() + ":" + job.id(),
                        job.title().trim(),
                        board.company(),
                        job.location() == null ? "" : nullToEmpty(job.location().name()),
                        null,
                        null,
                        null,
                        makeFullDescription(job.content()),
                        job.absoluteUrl().trim(),
                        board.company(),
                        "GREENHOUSE",
                        board.token() + ":" + job.id(),
                        "NEEDS_VERIFICATION"
                ));
                if (candidates.size() >= limit) {
                    return candidates;
                }
            }
        }
        return candidates;
    }

    private List<Board> parseBoards() {
        if (configuredBoards == null || configuredBoards.isBlank()) {
            throw new JobDiscoveryConfigurationException(
                    "Nenhum board Greenhouse configurado. Defina JOBMATCH_GREENHOUSE_BOARDS como token|Empresa."
            );
        }

        List<Board> boards = new ArrayList<>();
        for (String configuredBoard : configuredBoards.split(";")) {
            String[] parts = configuredBoard.trim().split("\\|", 2);
            if (parts.length != 2 || !parts[0].matches("[A-Za-z0-9_-]{1,100}") || parts[1].isBlank()) {
                throw new JobDiscoveryConfigurationException(
                        "JOBMATCH_GREENHOUSE_BOARDS deve conter entradas token|Empresa separadas por ponto e vírgula."
                );
            }
            boards.add(new Board(parts[0], parts[1].trim()));
        }
        return boards;
    }

    private String makeFullDescription(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String plainText = HtmlUtils.htmlUnescape(HtmlUtils.htmlUnescape(content));
        plainText = SCRIPT_BLOCK.matcher(plainText).replaceAll(" ");
        plainText = HTML_TAG.matcher(plainText).replaceAll(" ");
        plainText = plainText.replaceAll("\\s+", " ").trim();
        return PiiRedactor.redactField(plainText);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BoardJobsResponse(List<GreenhouseJob> jobs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GreenhouseJob(
            Long id,
            String title,
            @JsonProperty("absolute_url") String absoluteUrl,
            String content,
            GreenhouseLocation location
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GreenhouseLocation(String name) {
    }

    private record Board(String token, String company) {
    }
}
