package com.jobmatch.api.jobmatch;

import com.jobmatch.api.common.exception.ErrorResponse;
import com.jobmatch.api.common.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobmatch")
public class JobMatchController {

    private final ResumeProfileService profileService;
    private final JobDiscoveryService discoveryService;

    public JobMatchController(ResumeProfileService profileService, JobDiscoveryService discoveryService) {
        this.profileService = profileService;
        this.discoveryService = discoveryService;
    }

    @GetMapping("/profile")
    public ResumeProfileResponse getProfile(
            @RequestParam UUID resumeId,
            @RequestParam UUID userId
    ) {
        return profileService.getProfile(resumeId, userId);
    }

    @GetMapping("/profile/versions")
    public List<ResumeProfileResponse> getProfileVersions(
            @RequestParam UUID resumeId,
            @RequestParam UUID userId
    ) {
        return profileService.getVersions(resumeId, userId);
    }

    @PostMapping("/discover")
    public List<DiscoveredJobResponse> discoverJobs(@Valid @RequestBody JobDiscoveryRequest request) {
        return discoveryService.discover(request);
    }

    @GetMapping("/evaluations")
    public List<DiscoveredJobResponse> listResumeEvaluations(
            @RequestParam UUID resumeId,
            @RequestParam UUID userId
    ) {
        return discoveryService.listResumeEvaluations(resumeId, userId);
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
