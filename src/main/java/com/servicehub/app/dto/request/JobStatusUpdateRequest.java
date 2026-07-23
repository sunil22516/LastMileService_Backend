package com.servicehub.app.dto.request;

import com.servicehub.app.entity.JobStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class JobStatusUpdateRequest {

    @NotNull(message = "Status is required")
    private JobStatus status;
}
