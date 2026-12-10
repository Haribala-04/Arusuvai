package com.arusuvai.entity;

import java.util.List;

public enum ReservationStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED,
    COMPLETED;

    /** Statuses that hold a table. Cancelled/rejected/completed reservations release it. */
    public static final List<ReservationStatus> BLOCKING = List.of(PENDING, CONFIRMED);

    public boolean isBlocking() {
        return BLOCKING.contains(this);
    }
}
