package com.servicehub.app.service;

import com.servicehub.app.dto.request.JobCreateRequest;
import com.servicehub.app.dto.response.JobResponse;
import com.servicehub.app.entity.*;
import com.servicehub.app.exception.BadRequestException;
import com.servicehub.app.exception.ResourceNotFoundException;
import com.servicehub.app.exception.UnauthorizedActionException;
import com.servicehub.app.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class JobService {

    private final ServiceRequestRepository jobRepository;
    private final CategoryService categoryService;
    private final UserService userService;

    /**
     * Allowed forward transitions in the job lifecycle state machine.
     */
    private static final Set<JobStatus> ACCEPTABLE_FROM = Set.of(JobStatus.PENDING);

    @Transactional
    public JobResponse createJob(Long customerId, JobCreateRequest request) {
        User customer = userService.getEntityById(customerId);
        if (customer.getRole() != Role.CUSTOMER) {
            throw new UnauthorizedActionException("Only customers can create service requests");
        }

        Category category = categoryService.getEntityById(request.getCategoryId());

        ServiceRequest job = ServiceRequest.builder()
                .customer(customer)
                .category(category)
                .description(request.getDescription())
                .location(request.getLocation())
                .price(request.getPrice())
                .status(JobStatus.PENDING)
                .build();

        return toResponse(jobRepository.save(job));
    }

    public List<JobResponse> getOpenJobs() {
        return jobRepository.findByStatus(JobStatus.PENDING).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<JobResponse> getMyJobsAsCustomer(Long customerId) {
        return jobRepository.findByCustomerId(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<JobResponse> getMyJobsAsTechnician(Long technicianId) {
        return jobRepository.findByTechnicianId(technicianId).stream()
                .map(this::toResponse)
                .toList();
    }

    public JobResponse getById(Long jobId) {
        return toResponse(getEntityById(jobId));
    }

    public ServiceRequest getEntityById(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));
    }

    @Transactional
    public JobResponse acceptJob(Long jobId, Long technicianId) {
        User technician = userService.getEntityById(technicianId);
        if (technician.getRole() != Role.TECHNICIAN) {
            throw new UnauthorizedActionException("Only technicians can accept jobs");
        }

        ServiceRequest job = getEntityById(jobId);

        if (!ACCEPTABLE_FROM.contains(job.getStatus())) {
            throw new BadRequestException("Job cannot be accepted from status: " + job.getStatus());
        }

        job.setTechnician(technician);
        job.setStatus(JobStatus.ACCEPTED);
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse updateStatus(Long jobId, Long requesterId, Role requesterRole, JobStatus newStatus) {
        ServiceRequest job = getEntityById(jobId);

        boolean isOwner = job.getCustomer().getId().equals(requesterId);
        boolean isAssignedTechnician = job.getTechnician() != null && job.getTechnician().getId().equals(requesterId);

        if (!isOwner && !isAssignedTechnician && requesterRole != Role.ADMIN) {
            throw new UnauthorizedActionException("You are not authorized to update this job");
        }

        validateTransition(job.getStatus(), newStatus, isOwner, isAssignedTechnician, requesterRole);

        job.setStatus(newStatus);
        if (newStatus == JobStatus.COMPLETED) {
            job.setCompletedAt(LocalDateTime.now());
        }

        return toResponse(jobRepository.save(job));
    }

    private void validateTransition(JobStatus current, JobStatus target, boolean isOwner, boolean isTechnician, Role role) {
        if (current == target) {
            throw new BadRequestException("Job is already in status: " + current);
        }
        if (current == JobStatus.COMPLETED || current == JobStatus.CANCELLED) {
            throw new BadRequestException("Cannot change status of a " + current + " job");
        }

        switch (target) {
            case IN_PROGRESS -> {
                if (current != JobStatus.ACCEPTED) {
                    throw new BadRequestException("Job must be ACCEPTED before moving to IN_PROGRESS");
                }
                if (!isTechnician && role != Role.ADMIN) {
                    throw new UnauthorizedActionException("Only the assigned technician can start the job");
                }
            }
            case COMPLETED -> {
                if (current != JobStatus.IN_PROGRESS) {
                    throw new BadRequestException("Job must be IN_PROGRESS before it can be COMPLETED");
                }
                if (!isTechnician && role != Role.ADMIN) {
                    throw new UnauthorizedActionException("Only the assigned technician can complete the job");
                }
            }
            case CANCELLED -> {
                if (!isOwner && role != Role.ADMIN) {
                    throw new UnauthorizedActionException("Only the customer who created the job can cancel it");
                }
            }
            case ACCEPTED, PENDING -> throw new BadRequestException("Cannot manually transition to " + target);
        }
    }

    private JobResponse toResponse(ServiceRequest job) {
        return JobResponse.builder()
                .id(job.getId())
                .customer(AuthService.toUserResponse(job.getCustomer()))
                .technician(job.getTechnician() != null ? AuthService.toUserResponse(job.getTechnician()) : null)
                .category(job.getCategory() != null ? com.servicehub.app.dto.response.CategoryResponse.builder()
                        .id(job.getCategory().getId())
                        .name(job.getCategory().getName())
                        .description(job.getCategory().getDescription())
                        .build() : null)
                .description(job.getDescription())
                .location(job.getLocation())
                .status(job.getStatus())
                .price(job.getPrice())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .completedAt(job.getCompletedAt())
                .build();
    }
}
