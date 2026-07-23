package com.servicehub.app.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewResponse {
    private Long id;
    private Long jobId;
    private String reviewerName;
    private String technicianName;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
}
