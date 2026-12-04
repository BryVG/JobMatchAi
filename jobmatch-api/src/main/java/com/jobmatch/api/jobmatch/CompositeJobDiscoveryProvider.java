
package com.jobmatch.api.jobmatch;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@Primary
public class CompositeJobDiscoveryProvider implements JobDiscoveryProvider {

    private final List<JobDiscoveryProvider> providers;
    private final int globalLimit;

    private static final Logger log =
        LoggerFactory.getLogger(CompositeJobDiscoveryProvider.class);

    public CompositeJobDiscoveryProvider(
            List<JobDiscoveryProvider> providers,
            @Value("${JOBMATCH_DISCOVERY_LIMIT:20}") int globalLimit
    ) {
        this.providers = providers.stream()
                .filter(provider -> !(provider instanceof CompositeJobDiscoveryProvider))
                .toList();

        this.globalLimit = globalLimit > 0 ? globalLimit : 20;
    }

    @Override
public List<OpportunityCandidate> findCandidates(JobDiscoveryRequest request) {
    List<OpportunityCandidate> candidates = new ArrayList<>();

    for (JobDiscoveryProvider provider : providers) {
        String providerName = provider.getClass().getSimpleName();

        try {
            log.info("Iniciando busca pelo provider: {}", providerName);

            List<OpportunityCandidate> providerCandidates =
                    provider.findCandidates(request);

            int count = providerCandidates == null
                    ? 0
                    : providerCandidates.size();

            log.info("Provider {} retornou {} oportunidades",
                    providerName, count);

            if (providerCandidates != null) {
                candidates.addAll(providerCandidates);
            }

        } catch (RuntimeException exception) {
            log.error("Erro ao executar provider {}: {}",
                    providerName, exception.getMessage(), exception);
        }
    }

    log.info("Total de oportunidades antes da deduplicação: {}",
            candidates.size());

    List<OpportunityCandidate> result = limitAndDeduplicate(candidates);

    log.info("Total após deduplicação: {}", result.size());

    return result;
}

    private List<OpportunityCandidate> limitAndDeduplicate(
            List<OpportunityCandidate> candidates
    ) {
        Map<String, OpportunityCandidate> unique = new LinkedHashMap<>();

        for (OpportunityCandidate candidate : candidates) {
            if (candidate == null || candidate.originalUrl() == null
                    || candidate.originalUrl().isBlank()) {
                continue;
            }

            String normalizedUrl = normalizeUrl(candidate.originalUrl());

            if (normalizedUrl.isBlank()) {
                continue;
            }

            String urlKey = "URL:" + normalizedUrl;

            String externalKey = candidate.provider() != null
                    && !candidate.provider().isBlank()
                    && candidate.externalId() != null
                    && !candidate.externalId().isBlank()
                    ? "EXT:" + candidate.provider().trim().toUpperCase(Locale.ROOT)
                            + ":" + candidate.externalId().trim()
                    : null;

            if (unique.containsKey(urlKey)) {
                continue;
            }

            if (externalKey != null && unique.containsKey(externalKey)) {
                continue;
            }

            if (externalKey != null) {
                unique.put(externalKey, candidate);
            }

            unique.put(urlKey, candidate);
        }

        return unique.values().stream()
                .distinct()
                .limit(globalLimit)
                .toList();
    }

    private String normalizeUrl(String url) {
        try {
            URI uri = URI.create(url.trim()).normalize();

            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || host == null) {
                return url.trim();
            }

            String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
            String normalizedHost = host.toLowerCase(Locale.ROOT);

            URI normalizedUri = new URI(
                    normalizedScheme,
                    uri.getUserInfo(),
                    normalizedHost,
                    uri.getPort(),
                    uri.getPath(),
                    uri.getQuery(),
                    null
            );

            return normalizedUri.toASCIIString();

        } catch (Exception exception) {
            return url.trim();
        }
    }
}
