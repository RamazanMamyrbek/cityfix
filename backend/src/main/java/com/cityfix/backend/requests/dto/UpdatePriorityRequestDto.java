package com.cityfix.backend.requests.dto;

import com.cityfix.backend.requests.entity.RequestPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdatePriorityRequestDto(
        @Schema(example = "HIGH")
        @NotNull(message = "Priority is required")
        RequestPriority priority
) {
}
