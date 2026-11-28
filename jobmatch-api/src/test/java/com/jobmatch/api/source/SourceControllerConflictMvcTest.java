package com.jobmatch.api.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobmatch.api.common.exception.GlobalExceptionHandler;
import com.jobmatch.api.monitored.UserMonitoredSourceRepository;
import com.jobmatch.api.monitored.UserMonitoredSourceService;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SourceControllerConflictMvcTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper = new ObjectMapper();
    private UserRepository userRepository = mock(UserRepository.class);
    private JobSourceRepository jobSourceRepository = mock(JobSourceRepository.class);
    private UserMonitoredSourceRepository monitoredRepository = mock(UserMonitoredSourceRepository.class);
    private UserMonitoredSourceService monitoredService = new UserMonitoredSourceService(
            monitoredRepository, userRepository, jobSourceRepository);

    @BeforeEach
    void setUp() {
        reset(userRepository, jobSourceRepository, monitoredRepository);
        SourceController controller = new SourceController(null, monitoredService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void deveRetornar409QuandoMonitoramentoDuplicado() throws Exception {
        java.util.UUID userId = java.util.UUID.randomUUID();
        java.util.UUID sourceId = java.util.UUID.randomUUID();

        // Simula que usuário e fonte existem
        User user = new User();
        user.setId(userId);
        user.setName("Usuário Teste");
        user.setEmail("test@test.com");
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));

        JobSource source = new JobSource();
        source.setId(sourceId);
        source.setName("Fonte Teste");
        source.setBaseUrl("https://fonte.test.com");
        source.setSourceType(SourceType.JOB_BOARD);
        source.setStatus(JobSourceStatus.ACTIVE);
        when(jobSourceRepository.findById(sourceId)).thenReturn(java.util.Optional.of(source));

        // Simula que monitoramento já existe
        when(monitoredRepository.existsByUserIdAndSourceId(userId, sourceId)).thenReturn(true);

        SourceMonitorRequestDTO dto = new SourceMonitorRequestDTO();
        dto.setUserId(userId);
        dto.setSourceId(sourceId);

        mockMvc.perform(post("/api/sources/monitor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }
}