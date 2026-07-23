package com.servicehub.app.controller;

import com.servicehub.app.dto.request.ReviewCreateRequest;
import com.servicehub.app.dto.response.ReviewResponse;
import com.servicehub.app.security.UserPrincipal;
import com.servicehub.app.service.ReviewService;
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
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Post-job review and reputation endpoints")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ReviewResponse> createReview(@AuthenticationPrincipal UserPrincipal principal,
                                                         @Valid @RequestBody ReviewCreateRequest request) {
        ReviewResponse review = reviewService.createReview(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(review);
    }

    @GetMapping("/technician/{technicianId}")
    public List<ReviewResponse> getReviewsForTechnician(@PathVariable Long technicianId) {
        return reviewService.getReviewsForTechnician(technicianId);
    }
}
