package com.cityfix.backend.requests.dto;

import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.RequestStatusHistory;
import com.cityfix.backend.users.dto.UserSummaryDto;
import com.cityfix.backend.users.entity.Role;
import java.time.Instant;

public record RequestStatusHistoryResponseDto(
        Long id,
        Long requestId,
        RequestStatus oldStatus,
        RequestStatus newStatus,
        UserSummaryDto changedBy,
        Role changedByRole,
        String comment,
        Instant createdAt
) {

    public static RequestStatusHistoryResponseDto from(RequestStatusHistory entry) {
        return new RequestStatusHistoryResponseDto(
                entry.getId(),
                entry.getRequest().getId(),
                entry.getOldStatus(),
                entry.getNewStatus(),
                UserSummaryDto.from(entry.getChangedBy()),
                entry.getChangedBy().getRole(),
                entry.getComment(),
                entry.getCreatedAt()
        );
    }
}
