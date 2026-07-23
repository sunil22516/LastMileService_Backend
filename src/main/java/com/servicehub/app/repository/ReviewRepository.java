package com.servicehub.app.repository;

import com.servicehub.app.entity.Review;
import com.servicehub.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByTechnician(User technician);
    Optional<Review> findByJobId(Long jobId);
}
