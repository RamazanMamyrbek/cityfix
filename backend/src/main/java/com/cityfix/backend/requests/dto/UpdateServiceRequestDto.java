package com.cityfix.backend.requests.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateServiceRequestDto(
        @Schema(example = "Не работает фонарь у подъезда")
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 120, message = "Title must be between 5 and 120 characters")
        String title,

        @Schema(example = "Уличный фонарь возле второго подъезда не включается вечером.")
        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
        String description,

        @Schema(example = "ул. Примерная, 12, подъезд 2")
        @NotBlank(message = "Address is required")
        @Size(min = 5, max = 200, message = "Address must be between 5 and 200 characters")
        String address,

        @Schema(example = "2")
        @NotNull(message = "Category is required")
        @Positive(message = "Category ID must be positive")
        Long categoryId,

        @Schema(example = "1")
        @NotNull(message = "District is required")
        @Positive(message = "District ID must be positive")
        Long districtId
) {
}
