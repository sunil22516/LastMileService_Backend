package com.servicehub.app.dto.response;

import com.servicehub.app.entity.JobStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobResponse {
    private Long id;
    private UserResponse customer;
    private UserResponse technician;
    private CategoryResponse category;
    private String description;
    private String location;
    private JobStatus status;
    private Double price;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
}
