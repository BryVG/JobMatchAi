package com.jobmatch.api.matching;

import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.job.Job;
import com.jobmatch.api.job.JobRepository;
import com.jobmatch.api.resume.Resume;
import com.jobmatch.api.resume.ResumeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MatchResultService {

    private final MatchResultRepository matchResultRepository;
    private final ResumeRepository resumeRepository;
    private final JobRepository jobRepository;

    @Autowired
    public MatchResultService(MatchResultRepository matchResultRepository,
                              ResumeRepository resumeRepository,
                              JobRepository jobRepository) {
        this.matchResultRepository = matchResultRepository;
        this.resumeRepository = resumeRepository;
        this.jobRepository = jobRepository;
    }

    @Transactional
    public MatchResponseDTO analyzeMatch(UUID resumeId, UUID jobId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo não encontrado com ID: " + resumeId));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Vaga não encontrada com ID: " + jobId));

        MatchResult matchResult = new MatchResult();
        matchResult.setResume(resume);
        matchResult.setJob(job);
        matchResult.setStatus(MatchStatus.PENDING);
        matchResult.setCompatibilityScore(null);
        matchResult.setStrengths(null);
        matchResult.setMissingRequirements(null);
        matchResult.setAnalysis("Análise pendente de integração com mecanismo de compatibilidade (Gemini).");

        MatchResult saved = matchResultRepository.save(matchResult);
        return toDto(saved);
    }

    public List<MatchResponseDTO> listByUserId(UUID userId) {
        List<MatchResult> results = matchResultRepository.findByResumeUserId(userId);
        return results.stream()
                .map(this::toDto)
                .toList();
    }

    private MatchResponseDTO toDto(MatchResult matchResult) {
        return new MatchResponseDTO(
                matchResult.getId(),
                matchResult.getResume().getId(),
                matchResult.getJob().getId(),
                matchResult.getCompatibilityScore(),
                matchResult.getStatus(),
                matchResult.getStrengths(),
                matchResult.getMissingRequirements(),
                matchResult.getAnalysis(),
                matchResult.getCreatedAt()
        );
    }
}