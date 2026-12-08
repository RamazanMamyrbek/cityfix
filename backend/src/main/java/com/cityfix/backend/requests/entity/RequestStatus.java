package com.cityfix.backend.requests.entity;

public enum RequestStatus {
    NEW,
    ACCEPTED,
    IN_PROGRESS,
    RESOLVED,
    REJECTED;

    public boolean canTransitionTo(RequestStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case NEW -> target == ACCEPTED;
            case ACCEPTED -> target == IN_PROGRESS || target == REJECTED;
            case IN_PROGRESS -> target == RESOLVED || target == REJECTED;
            case RESOLVED, REJECTED -> false;
        };
    }
}
