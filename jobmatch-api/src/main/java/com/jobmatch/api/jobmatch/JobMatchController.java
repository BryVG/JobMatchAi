package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ErrorResponse;
import com.jobmatch.api.common.exception.ResourceNotFoundException;
import com.jobmatch.api.resume.ResumeRepository;
import com.jobmatch.api.resume.Resume;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import com.jobmatch.api.resume.ResumeService;
import com.jobmatch.api.resume.ResumeRepository;

@RestController
@RequestMapping("/api/jobmatch")
public class JobMatchController {

    private final ResumeProfileService profileService;
    private final JobDiscoveryService discoveryService;
    private ResumeService resumeService;
    private ResumeRepository resumeRepository;

    public JobMatchController(ResumeProfileService profileService, JobDiscoveryService discoveryService) {
        this.profileService = profileService;
        this.discoveryService = discoveryService;
    }

    @PostMapping(value = "/profile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeProfileResponse> uploadProfile(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "text", required = false) String text
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.extractAndSave(file, text));
    }

    @GetMapping("/profile")
    public ResumeProfileResponse getProfile(
            @RequestParam(value = "resumeId", required = false) UUID resumeId,
            @RequestParam(value = "userId", required = false) UUID userId
    ) {
        if (resumeId != null || userId != null) {
            if (resumeId == null || userId == null) {
                throw new IllegalArgumentException("resumeId e userId são obrigatórios juntos.");
            }
            return profileService.getProfile(resumeId, userId);
        }
        return profileService.getProfile();
    }

    @PutMapping("/profile")
    public ResumeProfileResponse updateProfile(
            @Valid @RequestBody ResumeProfileUpdateRequest request,
            @RequestParam(value = "resumeId", required = false) UUID resumeId,
            @RequestParam(value = "userId", required = false) UUID userId
    ) {
        if (resumeId != null || userId != null) {
            if (resumeId == null || userId == null) {
                throw new IllegalArgumentException("resumeId e userId são obrigatórios juntos.");
            }
            return profileService.updateProfile(resumeId, userId, request);
        }
        return profileService.updateProfile(request);
    }

    @PostMapping("/discover")
    public List<DiscoveredJobResponse> discoverJobs(@Valid @RequestBody(required = false) JobDiscoveryRequest request) {
        if (request == null) {
            return discoveryService.discover();
        }
        return discoveryService.discover(request);
    }

    @GetMapping("/jobs")
    public List<DiscoveredJobResponse> listJobs() {
        return discoveryService.listJobs();
    }

    @PutMapping("/jobs/{id}/status")
    public DiscoveredJobResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ApplicationStatusUpdateRequest request
    ) {
        return discoveryService.updateStatus(id, request.status());
    }

    @ExceptionHandler(JobDiscoveryConfigurationException.class)
    public ResponseEntity<ErrorResponse> handleConfiguration(JobDiscoveryConfigurationException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse(HttpStatus.SERVICE_UNAVAILABLE.value(), exception.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), exception.getMessage()));
    }
}
