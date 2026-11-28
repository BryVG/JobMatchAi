package com.jobmatch.api.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobmatch.api.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerConflictMvcTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper = new ObjectMapper();
    private UserRepository userRepository = mock(UserRepository.class);
    private UserService userService = new UserService(userRepository);

    @BeforeEach
    void setUp() {
        reset(userRepository);
        UserController controller = new UserController(userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void deveRetornar409QuandoEmailDuplicado() throws Exception {
        // Simula e-mail já cadastrado
        User existente = new User();
        existente.setId(java.util.UUID.randomUUID());
        existente.setName("Usuário Existente");
        existente.setEmail("dup@test.com");
        when(userRepository.findByEmail("dup@test.com")).thenReturn(java.util.Optional.of(existente));

        // Tenta cadastrar com mesmo e-mail via controller → deve retornar 409
        UserRequestDTO dto = new UserRequestDTO();
        dto.setName("Outro Nome");
        dto.setEmail("dup@test.com");
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRetornar400QuandoDadosInvalidos() throws Exception {
        UserRequestDTO dto = new UserRequestDTO();
        dto.setName("");
        dto.setEmail("email-invalido");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").exists());
    }
}