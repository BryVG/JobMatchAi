package com.jobmatch.api.resume;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.jobmatch.ResumeProfileService;
import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceExtendedTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ResumeProfileService profileService;

    private ResumeService resumeService;

    @TempDir
    Path tempDir;

    private UUID userId;
    private User user;
    private ResumeRequestDTO dto;

    @BeforeEach
    void setUp() {
        resumeService = new ResumeService(
                resumeRepository,
                userRepository,
                profileService,
                tempDir.toString(),
                1024L,
                "application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        );

        userId = UUID.randomUUID();
        user = new User();
        user.setId(userId);
        user.setName("Usuário Teste");
        user.setEmail("teste@test.com");

        dto = new ResumeRequestDTO();
        dto.setUserId(userId);
        dto.setFileName("curriculo.pdf");
        dto.setFileUrl("curriculo.pdf");
    }

    private MultipartFile createPdfFile(String fileName, byte[] content) {
        return new MockMultipartFile("file", fileName, "application/pdf", content);
    }

    private MultipartFile createDocxFile(String fileName, byte[] content) {
        return new MockMultipartFile("file", fileName, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", content);
    }

    // ==================== listByUserId ====================

    @Test
    void deveListarCurriculosQuandoUsuarioExisteComCurriculos() {
        when(userRepository.existsById(userId)).thenReturn(true);
        Resume resume1 = new Resume();
        resume1.setId(UUID.randomUUID());
        resume1.setUser(user);
        resume1.setFileName("curriculo1.pdf");
        Resume resume2 = new Resume();
        resume2.setId(UUID.randomUUID());
        resume2.setUser(user);
        resume2.setFileName("curriculo2.pdf");
        when(resumeRepository.findByUserId(userId)).thenReturn(List.of(resume1, resume2));

        List<ResumeResponseDTO> result = resumeService.listByUserId(userId);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("curriculo1.pdf", result.get(0).getFileName());
        assertEquals("curriculo2.pdf", result.get(1).getFileName());
        verify(userRepository, times(1)).existsById(userId);
        verify(resumeRepository, times(1)).findByUserId(userId);
    }

    @Test
    void deveRetornarListaVaziaQuandoUsuarioExisteSemCurriculos() {
        when(userRepository.existsById(userId)).thenReturn(true);
        when(resumeRepository.findByUserId(userId)).thenReturn(List.of());

        List<ResumeResponseDTO> result = resumeService.listByUserId(userId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(userRepository, times(1)).existsById(userId);
        verify(resumeRepository, times(1)).findByUserId(userId);
    }

    @Test
    void deveLancarResourceNotFoundExceptionQuandoUsuarioInexistente() {
        UUID idInexistente = UUID.randomUUID();
        when(userRepository.existsById(idInexistente)).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () ->
                resumeService.listByUserId(idInexistente));

        assertTrue(exception.getMessage().contains("Usuário não encontrado com ID: " + idInexistente));
        verify(resumeRepository, never()).findByUserId(any());
    }

    // ==================== deleteResume ====================

    @Test
    void deveExcluirCurriculoComSucesso() {
        UUID resumeId = UUID.randomUUID();
        Resume resume = new Resume();
        resume.setId(resumeId);
        resume.setUser(user);
        resume.setFileName("curriculo.pdf");
        resume.setFileUrl("stored.pdf");
        resume.setExtractedText("texto");
        resume.setCreatedAt(LocalDateTime.now());

        when(resumeRepository.findById(resumeId)).thenReturn(Optional.of(resume));

        resumeService.deleteResume(resumeId);

        verify(resumeRepository, times(1)).findById(resumeId);
        verify(resumeRepository, times(1)).delete(resume);
    }

    @Test
    void deveLancarResourceNotFoundExceptionQuandoCurriculoInexistente() {
        UUID idInexistente = UUID.randomUUID();
        when(resumeRepository.findById(idInexistente)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () ->
                resumeService.deleteResume(idInexistente));

        assertTrue(exception.getMessage().contains("Currículo não encontrado com ID: " + idInexistente));
        verify(resumeRepository, never()).delete(any());
    }

    // ==================== saveResume ====================

    @Test
    void deveRejeitarArquivoAcimaDoLimiteMaximo() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        byte[] content = new byte[2048];
        MultipartFile file = createPdfFile("grande.pdf", content);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                resumeService.saveResume(file, dto));

        assertTrue(exception.getMessage().contains("excede o tamanho máximo"));
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void deveRejeitarDocxEstruturalmenteInvalido() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        MultipartFile file = createDocxFile("invalido.docx", "não é um docx válido".getBytes());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                resumeService.saveResume(file, dto));

        assertTrue(exception.getMessage().contains("Apenas PDF"));
        verify(resumeRepository, never()).save(any());
    }
}