package com.cityfix.backend.requests.dto;

import com.cityfix.backend.requests.entity.RequestPriority;
import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.ServiceRequest;
import com.cityfix.backend.users.dto.UserSummaryDto;
import java.time.Instant;

public record ServiceRequestResponseDto(
        Long id,
        String title,
        String description,
        String address,
        Long categoryId,
        String categoryName,
        Long districtId,
        String districtName,
        RequestStatus status,
        RequestPriority priority,
        UserSummaryDto citizen,
        UserSummaryDto employee,
        boolean hasAttachment,
        String resolutionNote,
        Instant createdAt,
        Instant updatedAt
) {

    public static ServiceRequestResponseDto from(ServiceRequest request, boolean hasAttachment) {
        return new ServiceRequestResponseDto(
                request.getId(),
                request.getTitle(),
                request.getDescription(),
                request.getAddress(),
                request.getCategory().getId(),
                request.getCategory().getName(),
                request.getDistrict().getId(),
                request.getDistrict().getName(),
                request.getStatus(),
                request.getPriority(),
                UserSummaryDto.from(request.getCitizen()),
                UserSummaryDto.from(request.getEmployee()),
                hasAttachment,
                request.getResolutionNote(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
