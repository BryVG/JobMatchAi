package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GreenhouseJobDiscoveryProviderTest {

    @Test
    void readsConfiguredPublicBoardAndPreservesFullDescription() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://boards-api.greenhouse.io/v1/boards/example/jobs?content=true"))
                .andRespond(withSuccess("""
                        {"jobs":[
                          {"id":12,"title":"Backend Engineer","absolute_url":"https://boards.greenhouse.io/example/jobs/12",
                           "content":"<p>Java and Spring experience required.</p>","location":{"name":"Remote"}},
                          {"id":13,"title":"Analyst","absolute_url":"https://boards.greenhouse.io/example/jobs/13",
                           "content":"<script>tracking code</script>"}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        GreenhouseJobDiscoveryProvider provider = new GreenhouseJobDiscoveryProvider(
                builder,
                "example|Example Company"
        );

        List<OpportunityCandidate> candidates = provider.findCandidates(new JobDiscoveryRequest(
                UUID.randomUUID(), UUID.randomUUID(), null, null, null, null, 10
        ));

        assertEquals(2, candidates.size());
        assertEquals("Backend Engineer", candidates.get(0).title());
        assertEquals("Example Company", candidates.get(0).company());
        assertEquals("Java and Spring experience required.", candidates.get(0).descriptionText());
        assertNull(candidates.get(1).descriptionText());
        server.verify();
    }
}
