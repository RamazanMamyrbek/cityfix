package com.cityfix.backend.requests.dto;

public record CategoryStatDto(
        Long categoryId,
        String categoryName,
        long count
) {
}
