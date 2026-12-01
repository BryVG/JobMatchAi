package com.jobmatch.api.jobmatch;

import java.util.List;

public interface JobDiscoveryProvider {

    List<OpportunityCandidate> findCandidates(ResumeProfile profile);

    default List<OpportunityCandidate> findCandidates(ResumeProfile profile, JobDiscoveryRequest request) {
        return findCandidates(profile);
    }
}
