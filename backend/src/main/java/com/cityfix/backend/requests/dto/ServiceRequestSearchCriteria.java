package com.cityfix.backend.requests.dto;

import com.cityfix.backend.requests.entity.RequestPriority;
import com.cityfix.backend.requests.entity.RequestStatus;

public record ServiceRequestSearchCriteria(
        RequestStatus status,
        RequestPriority priority,
        Long districtId,
        Long categoryId,
        String search
) {
}
