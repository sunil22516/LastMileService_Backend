package com.servicehub.app.service;

import com.servicehub.app.dto.request.JobCreateRequest;
import com.servicehub.app.entity.*;
import com.servicehub.app.exception.BadRequestException;
import com.servicehub.app.exception.UnauthorizedActionException;
import com.servicehub.app.repository.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private ServiceRequestRepository jobRepository;
    @Mock
    private CategoryService categoryService;
    @Mock
    private UserService userService;

    @InjectMocks
    private JobService jobService;

    private User customer;
    private User technician;
    private ServiceRequest job;

    @BeforeEach
    void setUp() {
        customer = User.builder().id(1L).role(Role.CUSTOMER).fullName("Customer One").build();
        technician = User.builder().id(2L).role(Role.TECHNICIAN).fullName("Tech One").build();

        Category category = Category.builder().id(1L).name("Electrician").build();

        job = ServiceRequest.builder()
                .id(10L)
                .customer(customer)
                .category(category)
                .description("Fix wiring")
                .status(JobStatus.PENDING)
                .build();
    }

    @Test
    void createJob_rejectsNonCustomerRole() {
        User technicianAsRequester = User.builder().id(3L).role(Role.TECHNICIAN).build();
        when(userService.getEntityById(3L)).thenReturn(technicianAsRequester);

        JobCreateRequest request = new JobCreateRequest();
        request.setCategoryId(1L);
        request.setDescription("desc");
        request.setLocation("loc");

        assertThatThrownBy(() -> jobService.createJob(3L, request))
                .isInstanceOf(UnauthorizedActionException.class);
    }

    @Test
    void acceptJob_movesJobFromPendingToAccepted() {
        when(userService.getEntityById(2L)).thenReturn(technician);
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(ServiceRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = jobService.acceptJob(10L, 2L);

        assertThat(response.getStatus()).isEqualTo(JobStatus.ACCEPTED);
        assertThat(response.getTechnician().getId()).isEqualTo(2L);
    }

    @Test
    void updateStatus_cannotSkipDirectlyFromPendingToCompleted() {
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        assertThatThrownBy(() ->
                jobService.updateStatus(10L, 1L, Role.CUSTOMER, JobStatus.COMPLETED))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateStatus_onlyAssignedTechnicianCanCompleteJob() {
        job.setStatus(JobStatus.IN_PROGRESS);
        job.setTechnician(technician);
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        // customer (owner) tries to mark COMPLETED directly -> should be rejected;
        // only the assigned technician (or admin) may complete a job
        assertThatThrownBy(() ->
                jobService.updateStatus(10L, 1L, Role.CUSTOMER, JobStatus.COMPLETED))
                .isInstanceOf(UnauthorizedActionException.class);
    }
}
