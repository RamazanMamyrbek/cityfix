package com.cityfix.backend.requests.entity;

public enum RequestPriority {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    CRITICAL(4);

    private final int rank;

    RequestPriority(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}
