package com.servicehub.app.controller;

import com.servicehub.app.dto.request.JobCreateRequest;
import com.servicehub.app.dto.request.JobStatusUpdateRequest;
import com.servicehub.app.dto.response.JobResponse;
import com.servicehub.app.security.UserPrincipal;
import com.servicehub.app.service.JobService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Tag(name = "Jobs", description = "Service request (job) lifecycle endpoints")
public class JobController {

    private final JobService jobService;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<JobResponse> createJob(@AuthenticationPrincipal UserPrincipal principal,
                                                  @Valid @RequestBody JobCreateRequest request) {
        JobResponse job = jobService.createJob(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(job);
    }

    @GetMapping("/open")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'ADMIN')")
    public List<JobResponse> getOpenJobs() {
        return jobService.getOpenJobs();
    }

    @GetMapping("/mine")
    public List<JobResponse> getMyJobs(@AuthenticationPrincipal UserPrincipal principal) {
        return switch (principal.getUser().getRole()) {
            case CUSTOMER -> jobService.getMyJobsAsCustomer(principal.getId());
            case TECHNICIAN -> jobService.getMyJobsAsTechnician(principal.getId());
            case ADMIN -> jobService.getOpenJobs();
        };
    }

    @GetMapping("/{id}")
    public JobResponse getById(@PathVariable Long id) {
        return jobService.getById(id);
    }

    @PatchMapping("/{id}/accept")
    @PreAuthorize("hasRole('TECHNICIAN')")
    public JobResponse acceptJob(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return jobService.acceptJob(id, principal.getId());
    }

    @PatchMapping("/{id}/status")
    public JobResponse updateStatus(@PathVariable Long id,
                                     @AuthenticationPrincipal UserPrincipal principal,
                                     @Valid @RequestBody JobStatusUpdateRequest request) {
        return jobService.updateStatus(id, principal.getId(), principal.getUser().getRole(), request.getStatus());
    }
}
