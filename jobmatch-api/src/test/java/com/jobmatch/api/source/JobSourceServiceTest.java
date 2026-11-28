package com.jobmatch.api.source;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobSourceServiceTest {

    @Mock
    private JobSourceRepository jobSourceRepository;

    private JobSourceService jobSourceService;

    private JobSource sourceActive;
    private JobSource sourceUnderReview;
    private UUID sourceId;

    @BeforeEach
    void setUp() {
        jobSourceService = new JobSourceService(jobSourceRepository);

        sourceId = UUID.randomUUID();

        sourceActive = new JobSource();
        sourceActive.setId(sourceId);
        sourceActive.setName("Fonte Ativa");
        sourceActive.setBaseUrl("https://ativa.test.com");
        sourceActive.setSourceType(SourceType.JOB_BOARD);
        sourceActive.setStatus(JobSourceStatus.ACTIVE);

        sourceUnderReview = new JobSource();
        sourceUnderReview.setId(UUID.randomUUID());
        sourceUnderReview.setName("Fonte Em Análise");
        sourceUnderReview.setBaseUrl("https://analise.test.com");
        sourceUnderReview.setSourceType(SourceType.COMPANY_SITE);
        sourceUnderReview.setStatus(JobSourceStatus.UNDER_REVIEW);
    }

    // ==================== listSources ====================

    @Test
    void deveListarTodasAsFontesComSucesso() {
        when(jobSourceRepository.findAll()).thenReturn(List.of(sourceActive, sourceUnderReview));

        List<JobSourceDTO> result = jobSourceService.listSources();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Fonte Ativa", result.get(0).getName());
        assertEquals("Fonte Em Análise", result.get(1).getName());
        verify(jobSourceRepository, times(1)).findAll();
    }

    @Test
    void deveRetornarListaVaziaQuandoNenhumaFonteCadastrada() {
        when(jobSourceRepository.findAll()).thenReturn(List.of());

        List<JobSourceDTO> result = jobSourceService.listSources();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(jobSourceRepository, times(1)).findAll();
    }

    // ==================== listSourcesByStatus ====================

    @Test
    void deveListarFontesPorStatusComSucesso() {
        when(jobSourceRepository.findByStatus(JobSourceStatus.ACTIVE))
                .thenReturn(List.of(sourceActive));

        List<JobSourceDTO> result = jobSourceService.listSourcesByStatus(JobSourceStatus.ACTIVE);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(JobSourceStatus.ACTIVE, result.get(0).getStatus());
        verify(jobSourceRepository, times(1)).findByStatus(JobSourceStatus.ACTIVE);
    }

    @Test
    void deveRetornarListaVaziaQuandoNenhumaFonteTemOStatus() {
        when(jobSourceRepository.findByStatus(JobSourceStatus.UNSUPPORTED))
                .thenReturn(List.of());

        List<JobSourceDTO> result = jobSourceService.listSourcesByStatus(JobSourceStatus.UNSUPPORTED);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(jobSourceRepository, times(1)).findByStatus(JobSourceStatus.UNSUPPORTED);
    }

    // ==================== getSourceById ====================

    @Test
    void deveRetornarFonteQuandoEncontrada() {
        when(jobSourceRepository.findById(sourceId)).thenReturn(Optional.of(sourceActive));

        JobSourceDTO result = jobSourceService.getSourceById(sourceId);

        assertNotNull(result);
        assertEquals(sourceId, result.getId());
        assertEquals("Fonte Ativa", result.getName());
        assertEquals("https://ativa.test.com", result.getBaseUrl());
        assertEquals(SourceType.JOB_BOARD, result.getSourceType());
        assertEquals(JobSourceStatus.ACTIVE, result.getStatus());
        verify(jobSourceRepository, times(1)).findById(sourceId);
    }

    @Test
    void deveLancarResourceNotFoundExceptionQuandoFonteNaoEncontrada() {
        UUID idInexistente = UUID.randomUUID();
        when(jobSourceRepository.findById(idInexistente)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () ->
                jobSourceService.getSourceById(idInexistente));

        assertTrue(exception.getMessage().contains("Fonte não encontrada com ID: " + idInexistente));
        verify(jobSourceRepository, times(1)).findById(idInexistente);
    }
}