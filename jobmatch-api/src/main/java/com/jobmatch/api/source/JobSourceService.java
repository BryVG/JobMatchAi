package com.jobmatch.api.source;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class JobSourceService {

    private final JobSourceRepository jobSourceRepository;

    @Autowired
    public JobSourceService(JobSourceRepository jobSourceRepository) {
        this.jobSourceRepository = jobSourceRepository;
    }

    public List<JobSourceDTO> listSources() {
        List<JobSource> sources = jobSourceRepository.findAll();
        return sources.stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<JobSourceDTO> listSourcesByStatus(JobSourceStatus status) {
        List<JobSource> sources = jobSourceRepository.findByStatus(status);
        return sources.stream().map(this::toDto).collect(Collectors.toList());
    }

    public JobSourceDTO getSourceById(UUID id) {
        JobSource source = jobSourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fonte não encontrada com ID: " + id));
        return toDto(source);
    }

    private JobSourceDTO toDto(JobSource source) {
        return new JobSourceDTO(
                source.getId(),
                source.getName(),
                source.getBaseUrl(),
                source.getSourceType(),
                source.getStatus(),
                source.getCreatedAt()
        );
    }
}