package com.cityfix.backend.requests.dto;

import com.cityfix.backend.requests.entity.RequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateStatusRequestDto(
        @Schema(example = "IN_PROGRESS")
        @NotNull(message = "Status is required")
        RequestStatus status,

        @Schema(example = "Duplicate request already addressed")
        @Size(max = 1000, message = "Resolution note must not exceed 1000 characters")
        String resolutionNote
) {
}
