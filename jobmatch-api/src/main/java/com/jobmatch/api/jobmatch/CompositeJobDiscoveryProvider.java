package com.jobmatch.api.jobmatch;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.net.URI;

@Component
@Primary
public class CompositeJobDiscoveryProvider implements JobDiscoveryProvider {

    private final List<JobDiscoveryProvider> providers;
    private final int globalLimit;

    public CompositeJobDiscoveryProvider(
            List<JobDiscoveryProvider> providers,
            @Value("${JOBMATCH_DISCOVERY_LIMIT:20}") int globalLimit
    ) {
        this.providers = providers.stream()
                .filter(provider -> !(provider instanceof CompositeJobDiscoveryProvider))
                .toList();
        this.globalLimit = globalLimit;
    }

    @Override
    public List<OpportunityCandidate> findCandidates(ResumeProfile profile) {
        List<OpportunityCandidate> candidates = new ArrayList<>();
        for (JobDiscoveryProvider provider : providers) {
            try {
                candidates.addAll(provider.findCandidates(profile));
            } catch (RuntimeException exception) {
                // A provider failure must not prevent other discovery sources.
            }
        }
        return limitAndDeduplicate(candidates);
    }

    @Override
    public List<OpportunityCandidate> findCandidates(ResumeProfile profile, JobDiscoveryRequest request) {
        List<OpportunityCandidate> candidates = new ArrayList<>();
        for (JobDiscoveryProvider provider : providers) {
            try {
                candidates.addAll(provider.findCandidates(profile, request));
            } catch (RuntimeException exception) {
                // A provider failure must not prevent other discovery sources.
            }
        }
        return limitAndDeduplicate(candidates);
    }

    private List<OpportunityCandidate> limitAndDeduplicate(List<OpportunityCandidate> candidates) {
        Map<String, OpportunityCandidate> unique = new LinkedHashMap<>();
        for (OpportunityCandidate candidate : candidates) {
            if (candidate == null || candidate.originalUrl() == null) {
                continue;
            }
            String urlKey = "URL:" + normalizeUrl(candidate.originalUrl());
            String externalKey = candidate.provider() != null && candidate.externalId() != null
                    ? "EXT:" + candidate.provider().toUpperCase() + ":" + candidate.externalId()
                    : null;
            if (!unique.containsKey(urlKey) && (externalKey == null || !unique.containsKey(externalKey))) {
                if (externalKey != null) {
                    unique.put(externalKey, candidate);
                }
                unique.put(urlKey, candidate);
            }
        }
        int limit = globalLimit > 0 ? globalLimit : 20;
        return unique.values().stream().distinct().limit(limit).toList();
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
            return url == null ? "" : url.trim();
        }
    }
}
