package com.jobmatch.api.user;

import com.jobmatch.api.common.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceConflictTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void deveLancarConflictExceptionQuandoEmailJaCadastrado() {
        // Cadastra primeiro usuário
        UserRequestDTO dto1 = new UserRequestDTO();
        dto1.setName("Usuário Teste");
        dto1.setEmail("conflito@test.com");
        userService.createUser(dto1);

        // Tenta cadastrar com mesmo e-mail
        UserRequestDTO dto2 = new UserRequestDTO();
        dto2.setName("Outro Nome");
        dto2.setEmail("conflito@test.com");

        ConflictException exception = assertThrows(ConflictException.class, () ->
                userService.createUser(dto2));

        assertTrue(exception.getMessage().contains("E-mail já cadastrado"));
    }
}