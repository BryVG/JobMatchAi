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

    @Autowired
    public GreenhouseJobDiscoveryProvider(
            @Value("${JOBMATCH_GREENHOUSE_BOARDS:}") String configuredBoards
    ) {
        this(RestClient.builder(), configuredBoards);
    }

    GreenhouseJobDiscoveryProvider(RestClient.Builder restClientBuilder, String configuredBoards) {
        this.restClient = restClientBuilder.baseUrl("https://boards-api.greenhouse.io").build();
        this.configuredBoards = configuredBoards;
    }

    @Override
    public List<Candidate> findCandidates(ResumeProfile profile) {
        List<Board> boards = parseBoards();
        List<Candidate> candidates = new ArrayList<>();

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
                candidates.add(new Candidate(
                        board.token() + ":" + job.id(),
                        job.title().trim(),
                        board.company(),
                        job.location() == null ? "" : nullToEmpty(job.location().name()),
                        job.absoluteUrl().trim(),
                        makeSnippet(job.content())
                ));
                if (candidates.size() >= MAX_CANDIDATES) {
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

    private String makeSnippet(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String plainText = HtmlUtils.htmlUnescape(HtmlUtils.htmlUnescape(content));
        plainText = SCRIPT_BLOCK.matcher(plainText).replaceAll(" ");
        plainText = HTML_TAG.matcher(plainText).replaceAll(" ");
        plainText = plainText.replaceAll("\\s+", " ").trim();
        String safeText = PiiRedactor.redactField(plainText);
        if (safeText.length() <= 600) {
            return safeText;
        }
        return safeText.substring(0, 600);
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
