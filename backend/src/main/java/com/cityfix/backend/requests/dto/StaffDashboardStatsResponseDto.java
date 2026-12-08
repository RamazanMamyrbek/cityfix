package com.cityfix.backend.requests.dto;

import java.util.List;

public record StaffDashboardStatsResponseDto(
        long totalRequests,
        long newCount,
        long inProcessingCount,
        long acceptedCount,
        long inProgressCount,
        long resolvedCount,
        long rejectedCount,
        List<CategoryStatDto> byCategory
) {
}
