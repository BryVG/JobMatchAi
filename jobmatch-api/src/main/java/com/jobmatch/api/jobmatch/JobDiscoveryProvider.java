package com.jobmatch.api.jobmatch;

import java.util.List;

public interface JobDiscoveryProvider {

    List<Candidate> findCandidates(ResumeProfile profile);

    record Candidate(
            String candidateId,
            String title,
            String company,
            String location,
            String originalUrl,
            String snippet
    ) {
    }
}
