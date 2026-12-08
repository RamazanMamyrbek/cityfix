package com.cityfix.backend.notifications.event;

import com.cityfix.backend.requests.entity.RequestStatus;

public record RequestStatusChangedEvent(
        Long requestId,
        String requestTitle,
        String citizenEmail,
        String citizenName,
        RequestStatus newStatus,
        String resolutionNote
) {
}
