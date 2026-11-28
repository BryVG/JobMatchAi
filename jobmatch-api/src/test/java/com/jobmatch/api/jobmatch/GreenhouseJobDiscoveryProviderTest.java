package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GreenhouseJobDiscoveryProviderTest {

    @Test
    void readsConfiguredPublicBoardAndReducesDescriptionToSnippet() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://boards-api.greenhouse.io/v1/boards/example/jobs?content=true"))
                .andRespond(withSuccess("""
                        {"jobs":[
                          {"id":12,"title":"Backend Engineer","absolute_url":"https://boards.greenhouse.io/example/jobs/12",
                           "content":"<p>Java and Spring experience required.</p>","location":{"name":"Remote"}}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        GreenhouseJobDiscoveryProvider provider = new GreenhouseJobDiscoveryProvider(
                builder,
                "example|Example Company"
        );

        List<JobDiscoveryProvider.Candidate> candidates = provider.findCandidates(new ResumeProfile());

        assertEquals(1, candidates.size());
        assertEquals("Backend Engineer", candidates.get(0).title());
        assertEquals("Example Company", candidates.get(0).company());
        assertEquals("Java and Spring experience required.", candidates.get(0).snippet());
        server.verify();
    }
}
