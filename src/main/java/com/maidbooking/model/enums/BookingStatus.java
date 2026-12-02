package com.maidbooking.model.enums;

import java.util.List;

public enum BookingStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    CANCELLED,
    COMPLETED;

    public static final List<BookingStatus> ACTIVE_STATUSES = List.of(PENDING_PAYMENT, CONFIRMED);
}
