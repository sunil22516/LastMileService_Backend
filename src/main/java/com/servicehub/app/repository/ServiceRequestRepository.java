package com.servicehub.app.repository;

import com.servicehub.app.entity.JobStatus;
import com.servicehub.app.entity.ServiceRequest;
import com.servicehub.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    List<ServiceRequest> findByStatus(JobStatus status);
    List<ServiceRequest> findByCustomer(User customer);
    List<ServiceRequest> findByTechnician(User technician);
    List<ServiceRequest> findByCustomerId(Long customerId);
    List<ServiceRequest> findByTechnicianId(Long technicianId);
}
