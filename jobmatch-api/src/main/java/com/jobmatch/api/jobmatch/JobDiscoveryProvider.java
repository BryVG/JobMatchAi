package com.jobmatch.api.jobmatch;

import java.util.List;

public interface JobDiscoveryProvider {

    List<OpportunityCandidate> findCandidates(JobDiscoveryRequest request);
}
