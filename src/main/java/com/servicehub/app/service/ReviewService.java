package com.servicehub.app.service;

import com.servicehub.app.dto.request.ReviewCreateRequest;
import com.servicehub.app.dto.response.ReviewResponse;
import com.servicehub.app.entity.JobStatus;
import com.servicehub.app.entity.Review;
import com.servicehub.app.entity.ServiceRequest;
import com.servicehub.app.entity.User;
import com.servicehub.app.exception.BadRequestException;
import com.servicehub.app.exception.DuplicateResourceException;
import com.servicehub.app.exception.UnauthorizedActionException;
import com.servicehub.app.repository.ReviewRepository;
import com.servicehub.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    // Bayesian smoothing prior: assumes every technician "starts" with
    // PRIOR_WEIGHT virtual reviews at PRIOR_MEAN, which pulls new/low-volume
    // technicians toward a neutral score and prevents a single 1-star or
    // 5-star review from swinging their reputation (cold-start + rating-gaming mitigation).
    private static final double PRIOR_MEAN = 4.0;
    private static final double PRIOR_WEIGHT = 5.0;

    private final ReviewRepository reviewRepository;
    private final JobService jobService;
    private final UserRepository userRepository;

    @Transactional
    public ReviewResponse createReview(Long reviewerId, ReviewCreateRequest request) {
        ServiceRequest job = jobService.getEntityById(request.getJobId());

        if (job.getStatus() != JobStatus.COMPLETED) {
            throw new BadRequestException("Only completed jobs can be reviewed");
        }
        if (!job.getCustomer().getId().equals(reviewerId)) {
            throw new UnauthorizedActionException("Only the customer who booked this job can leave a review");
        }
        if (job.getTechnician() == null) {
            throw new BadRequestException("This job has no assigned technician to review");
        }
        reviewRepository.findByJobId(job.getId()).ifPresent(r -> {
            throw new DuplicateResourceException("This job has already been reviewed");
        });

        User technician = job.getTechnician();

        Review review = Review.builder()
                .job(job)
                .reviewer(job.getCustomer())
                .technician(technician)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();
        Review saved = reviewRepository.save(review);

        applyBayesianUpdate(technician, request.getRating());

        return toResponse(saved);
    }

    private void applyBayesianUpdate(User technician, int newRating) {
        double currentWeightedSum = technician.getRatingAverage() * technician.getRatingCount();
        int newCount = technician.getRatingCount() + 1;
        double weightedSum = currentWeightedSum + newRating;

        double bayesianAverage = (PRIOR_WEIGHT * PRIOR_MEAN + weightedSum) / (PRIOR_WEIGHT + newCount);

        technician.setRatingAverage(Math.round(bayesianAverage * 100.0) / 100.0);
        technician.setRatingCount(newCount);
        userRepository.save(technician);
    }

    public List<ReviewResponse> getReviewsForTechnician(Long technicianId) {
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new com.servicehub.app.exception.ResourceNotFoundException("Technician not found"));
        return reviewRepository.findByTechnician(technician).stream()
                .map(this::toResponse)
                .toList();
    }

    private ReviewResponse toResponse(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .jobId(review.getJob().getId())
                .reviewerName(review.getReviewer().getFullName())
                .technicianName(review.getTechnician().getFullName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
