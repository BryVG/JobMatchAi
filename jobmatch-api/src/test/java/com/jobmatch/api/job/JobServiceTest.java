package com.jobmatch.api.job;

import com.jobmatch.api.common.exception.ConflictException;
import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.source.JobSource;
import com.jobmatch.api.source.JobSourceRepository;
import com.jobmatch.api.source.JobSourceStatus;
import com.jobmatch.api.source.SourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private JobSourceRepository jobSourceRepository;

    @InjectMocks
    private JobService jobService;

    private JobSource source;
    private JobRequestDTO dto;

    @BeforeEach
    void setUp() {
        source = new JobSource();
        source.setId(UUID.randomUUID());
        source.setName("Fonte Teste");
        source.setBaseUrl("https://fonte.test.com");
        source.setSourceType(SourceType.JOB_BOARD);
        source.setStatus(JobSourceStatus.ACTIVE);

        dto = new JobRequestDTO();
        dto.setTitle("Vaga Teste");
        dto.setCompany("Empresa Teste");
        dto.setDescription("Descrição da vaga");
        dto.setLocation("São Paulo");
        dto.setWorkMode(WorkMode.REMOTE);
        dto.setApplicationUrl("https://example.com/apply");
        dto.setSourceId(source.getId());
        dto.setExternalId(null);
        dto.setPublishedAt(null);
    }

    private Job criarJobComSource() {
        return Job.builder()
                .id(UUID.randomUUID())
                .title("Vaga Teste")
                .company("Empresa Teste")
                .description("Descrição da vaga")
                .location("São Paulo")
                .workMode(WorkMode.REMOTE)
                .applicationUrl("https://example.com/apply")
                .source(source)
                .externalId(null)
                .publishedAt(null)
                .build();
    }}