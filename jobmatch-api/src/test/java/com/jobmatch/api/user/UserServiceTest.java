package com.jobmatch.api.user;

import com.jobmatch.api.common.exception.ConflictException;
import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private UserRequestDTO dto;
    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        dto = new UserRequestDTO();
        dto.setName("Usuário Teste");
        dto.setEmail("teste@test.com");

        user = new User();
        user.setId(userId);
        user.setName("Usuário Teste");
        user.setEmail("teste@test.com");
        user.setCreatedAt(LocalDateTime.now());
    }

    // ==================== createUser ====================

    @Test
    void deveCadastrarUsuarioComSucesso() {
        when(userRepository.findByEmail(dto.getEmail())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponseDTO result = userService.createUser(dto);

        assertNotNull(result);
        assertEquals(userId, result.getId());
        assertEquals("Usuário Teste", result.getName());
        assertEquals("teste@test.com", result.getEmail());
        assertEquals(user.getCreatedAt(), result.getCreatedAt());
        verify(userRepository, times(1)).findByEmail(dto.getEmail());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void deveLancarConflictExceptionQuandoEmailDuplicado() {
        when(userRepository.findByEmail(dto.getEmail())).thenReturn(Optional.of(user));

        ConflictException exception = assertThrows(ConflictException.class, () ->
                userService.createUser(dto));

        assertTrue(exception.getMessage().contains("E-mail já cadastrado"));
        verify(userRepository, never()).save(any(User.class));
    }

    // ==================== getUserById ====================

    @Test
    void deveRetornarUsuarioQuandoEncontrado() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        UserResponseDTO result = userService.getUserById(userId);

        assertNotNull(result);
        assertEquals(userId, result.getId());
        assertEquals("Usuário Teste", result.getName());
        assertEquals("teste@test.com", result.getEmail());
        assertEquals(user.getCreatedAt(), result.getCreatedAt());
        verify(userRepository, times(1)).findById(userId);
    }

    @Test
    void deveLancarResourceNotFoundExceptionQuandoUsuarioNaoEncontrado() {
        UUID idInexistente = UUID.randomUUID();
        when(userRepository.findById(idInexistente)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () ->
                userService.getUserById(idInexistente));

        assertTrue(exception.getMessage().contains("Usuário não encontrado com ID: " + idInexistente));
    }
}