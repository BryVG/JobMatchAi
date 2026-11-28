package com.jobmatch.api.job;

import com.jobmatch.api.common.exception.ConflictException;
import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.source.JobSource;
import com.jobmatch.api.source.JobSourceRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final JobSourceRepository jobSourceRepository;

    public JobService(JobRepository jobRepository, JobSourceRepository jobSourceRepository) {
        this.jobRepository = jobRepository;
        this.jobSourceRepository = jobSourceRepository;
    }

    public JobResponseDTO createJob(JobRequestDTO dto) {
        
        JobSource source = jobSourceRepository.findById(dto.getSourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Fonte não encontrada com ID: " + dto.getSourceId()));

        String externalId = (dto.getExternalId() == null || dto.getExternalId().isBlank())
                ? null
                : dto.getExternalId();

        if (externalId != null && jobRepository
                .findBySourceIdAndExternalId(source.getId(), externalId)
                .isPresent()) {

            throw new ConflictException("Vaga já cadastrada");
        }

        if (externalId == null
                && dto.getApplicationUrl() != null
                && !dto.getApplicationUrl().isBlank()
                && jobRepository.findBySourceIdAndApplicationUrl(
                        source.getId(),
                        dto.getApplicationUrl()
                ).isPresent()) {

            throw new ConflictException("Vaga já cadastrada");
        }

Job job = Job.builder()
        .title(dto.getTitle())
        .company(dto.getCompany())
        .description(dto.getDescription())
        .location(dto.getLocation())
        .workMode(dto.getWorkMode())
        .applicationUrl(dto.getApplicationUrl())
        .source(source)
        .externalId(externalId)
        .publishedAt(dto.getPublishedAt())
        .build();

return toDto(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public List<JobResponseDTO> listJobs(String title, String company, String location, WorkMode workMode) {
        Specification<Job> spec = JobSpecification.withFilters(title, company, location, workMode);
        return jobRepository.findAll(spec).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public JobResponseDTO getJobById(UUID id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vaga não encontrada com ID: " + id));
        return toDto(job);
    }

    @Transactional
    public void deleteJob(UUID id) {
        if (!jobRepository.existsById(id)) {
            throw new ResourceNotFoundException("Vaga não encontrada com ID: " + id);
        }
        jobRepository.deleteById(id);
    }

    private JobResponseDTO toDto(Job job) {
        JobSource source = job.getSource();
        return JobResponseDTO.builder()
                .id(job.getId())
                .title(job.getTitle())
                .company(job.getCompany())
                .description(job.getDescription())
                .location(job.getLocation())
                .workMode(job.getWorkMode())
                .applicationUrl(job.getApplicationUrl())
                .sourceId(source.getId())
                .sourceName(source.getName())
                .externalId(job.getExternalId())
                .publishedAt(job.getPublishedAt())
                .createdAt(job.getCreatedAt())
                .build();
    }

    
}
