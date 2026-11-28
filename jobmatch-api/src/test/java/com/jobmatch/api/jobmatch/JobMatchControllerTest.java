package com.jobmatch.api.jobmatch;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobmatch.api.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JobMatchControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private ResumeProfileService profileService;
    private JobDiscoveryService discoveryService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        profileService = mock(ResumeProfileService.class);
        discoveryService = mock(JobDiscoveryService.class);
        JobMatchController controller = new JobMatchController(profileService, discoveryService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void uploadsTextAndReturnsStructuredProfile() throws Exception {
        ResumeProfileResponse response = new ResumeProfileResponse(
                UUID.randomUUID(), "Analista de Dados", "Pleno", List.of("Python"), null, null, null
        );
        when(profileService.extractAndSave(null, "Analista de Dados Pleno Python")).thenReturn(response);

        mockMvc.perform(multipart("/api/jobmatch/profile")
                        .param("text", "Analista de Dados Pleno Python"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetRole").value("Analista de Dados"))
                .andExpect(jsonPath("$.skills[0]").value("Python"));
    }

    @Test
    void returnsSortedJobsEndpointResult() throws Exception {
        when(discoveryService.listJobs()).thenReturn(List.of(
                new DiscoveredJobResponse(
                        UUID.randomUUID(), "Engenheiro", "Empresa", "https://example.com/job",
                        90, "Stack compatível.", ApplicationStatus.SALVA, null
                )
        ));

        mockMvc.perform(get("/api/jobmatch/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].compatibilityScore").value(90));
    }

    @Test
    void updatesApplicationStatus() throws Exception {
        UUID id = UUID.randomUUID();
        DiscoveredJobResponse response = new DiscoveredJobResponse(
                id, "Engenheiro", "Empresa", "https://example.com/job",
                90, "Stack compatível.", ApplicationStatus.ENTREVISTA, null
        );
        when(discoveryService.updateStatus(eq(id), eq(ApplicationStatus.ENTREVISTA))).thenReturn(response);

        mockMvc.perform(put("/api/jobmatch/jobs/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ApplicationStatusUpdateRequest(ApplicationStatus.ENTREVISTA)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREVISTA"));
        verify(discoveryService).updateStatus(id, ApplicationStatus.ENTREVISTA);
    }

    @Test
    void triggersDiscoveryEndpoint() throws Exception {
        when(discoveryService.discover()).thenReturn(List.of());

        mockMvc.perform(post("/api/jobmatch/discover"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
