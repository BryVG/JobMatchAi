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
    void getsCurrentResumeVersionByResumeAndUser() throws Exception {
        UUID resumeId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ResumeProfileResponse response = profileResponse(resumeId);
        when(profileService.getProfile(resumeId, userId)).thenReturn(response);

        mockMvc.perform(get("/api/jobmatch/profile")
                        .param("resumeId", resumeId.toString())
                        .param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNumber").value(2))
                .andExpect(jsonPath("$.fileHash").value("abc123"));
    }

    @Test
    void returnsResumeVersionHistory() throws Exception {
        UUID resumeId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(profileService.getVersions(resumeId, userId)).thenReturn(List.of(profileResponse(resumeId)));

        mockMvc.perform(get("/api/jobmatch/profile/versions")
                        .param("resumeId", resumeId.toString())
                        .param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].versionNumber").value(2));
    }

    @Test
    void returnsDiscoveredJobs() throws Exception {
        when(discoveryService.listJobs()).thenReturn(List.of(
                new DiscoveredJobResponse(
                        UUID.randomUUID(), "Engenheiro", "Empresa", "https://example.com/job",
                        90, "Resumo estruturado.", ApplicationStatus.SALVA, null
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
                90, "Resumo estruturado.", ApplicationStatus.ENTREVISTA, null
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
    void requiresUserRequestForDiscovery() throws Exception {
        UUID resumeId = UUID.randomUUID();
        JobDiscoveryRequest request = new JobDiscoveryRequest(
                UUID.randomUUID(), resumeId, "Biólogo", "Manaus", 20, "Pleno", 10
        );
        when(discoveryService.discover(any())).thenReturn(List.of());

        mockMvc.perform(post("/api/jobmatch/discover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        verify(discoveryService).discover(eq(request));
    }

    private ResumeProfileResponse profileResponse(UUID resumeId) {
        return new ResumeProfileResponse(
                UUID.randomUUID(), resumeId, 2, "resume.pdf", "abc123",
                4096L, "application/pdf", "DELETED", null, null
        );
    }
}
