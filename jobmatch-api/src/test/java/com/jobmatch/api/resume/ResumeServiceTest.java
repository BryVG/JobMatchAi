package com.jobmatch.api.resume;

import com.jobmatch.api.user.User;
import com.jobmatch.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResumeServiceTest {

    private ResumeRepository resumeRepository;
    private UserRepository userRepository;
    private com.jobmatch.api.jobmatch.ResumeProfileService profileService;
    private ResumeService resumeService;

    @BeforeEach
    void setUp() {
        resumeRepository = mock(ResumeRepository.class);
        userRepository = mock(UserRepository.class);
        profileService = mock(com.jobmatch.api.jobmatch.ResumeProfileService.class);
        resumeService = new ResumeService(
                resumeRepository,
                userRepository,
                profileService,
                "uploads/resumes",
                10485760L,
                "application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        );
    }

    private MultipartFile createPdfFile(String fileName, byte[] content) {
        return new MockMultipartFile("file", fileName, "application/pdf", content);
    }

    private MultipartFile createDocxFile(String fileName, byte[] content) {
        return new MockMultipartFile("file", fileName, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", content);
    }

    private User createUser(UUID id) {
        User user = new User();
        user.setId(id);
        user.setName("Usuário Teste");
        user.setEmail("teste@test.com");
        return user;
    }

    private ResumeRequestDTO createDto(UUID userId) {
        ResumeRequestDTO dto = new ResumeRequestDTO();
        dto.setUserId(userId);
        dto.setFileName("curriculo.pdf");
        dto.setFileUrl("curriculo.pdf");
        return dto;
    }

    @Test
    void deveSalvarPdfValido() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));
        byte[] pdfContent = "%PDF-1.7\n%âãÏÓ\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        MultipartFile file = createPdfFile("curriculo.pdf", pdfContent);
        Resume savedResume = new Resume();
        UUID resumeId = UUID.randomUUID();
        savedResume.setId(resumeId);
        savedResume.setUser(user);
        savedResume.setFileName("curriculo.pdf");
        savedResume.setCreatedAt(java.time.LocalDateTime.now());
        when(profileService.createInitialResume(user, file, "curriculo.pdf")).thenReturn(
                new com.jobmatch.api.jobmatch.ResumeProfileResponse(
                        UUID.randomUUID(), resumeId, 1, "curriculo.pdf", "abc123",
                        (long) pdfContent.length, "application/pdf", "CONFIRMED", null, null
                )
        );
        when(resumeRepository.findById(resumeId)).thenReturn(java.util.Optional.of(savedResume));
        ResumeResponseDTO result = resumeService.saveResume(file, createDto(userId));
        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        assertEquals("curriculo.pdf", result.getFileName());
        verify(profileService).createInitialResume(user, file, "curriculo.pdf");
    }

    @Test
    void deveRejeitarDocx() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));
        byte[] docxContent = createMinimalDocxZip();
        MultipartFile file = createDocxFile("curriculo.docx", docxContent);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> resumeService.saveResume(file, createDto(userId))
        );
        assertTrue(exception.getMessage().contains("Apenas PDF"));
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void deveRejeitarMimeTypeNaoPermitido() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));
        MultipartFile file = new MockMultipartFile("file", "arquivo.exe", "application/executable", new byte[]{1, 2, 3});
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                resumeService.saveResume(file, createDto(userId)));
        assertTrue(exception.getMessage().contains("Tipo de arquivo não permitido"));
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void deveRejeitarConteudoIncompativelComMime() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));
        MultipartFile file = createPdfFile("falso.pdf", "Este não é um PDF válido".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                resumeService.saveResume(file, createDto(userId)));
        assertTrue(exception.getMessage().contains("assinatura %PDF-"));
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void deveRejeitarArquivoVazio() {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));
        MultipartFile file = new MockMultipartFile("file", "vazio.pdf", "application/pdf", new byte[0]);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                resumeService.saveResume(file, createDto(userId)));
        assertTrue(exception.getMessage().contains("não pode ser vazio"));
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void deveDelegarPersistenciaParaFluxoVersionado() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = createUser(userId);
        when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(user));
        byte[] pdfContent = "%PDF-1.7\n%âãÏÓ\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        MultipartFile file = createPdfFile("curriculo.pdf", pdfContent);
        when(profileService.createInitialResume(user, file, "curriculo.pdf"))
                .thenThrow(new RuntimeException("Falha de banco"));
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> resumeService.saveResume(file, createDto(userId)));
        assertEquals("Falha de banco", exception.getMessage());
        verify(resumeRepository, never()).save(any(Resume.class));
    }

    private byte[] createMinimalDocxZip() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zos.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return baos.toByteArray();
    }
}