package com.maidbooking.model.response;

import com.maidbooking.model.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingOccurrenceResponse(
        String id,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal amount,
        BookingStatus status) {
}
