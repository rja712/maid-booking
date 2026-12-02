package com.maidbooking.model.response;

import com.maidbooking.model.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long id,
        BookingStatus status,
        BigDecimal totalAmount,
        LocalDateTime holdExpiresAt,
        List<Visit> visits) {

    public record Visit(
            Long id,
            LocalDateTime startTime,
            LocalDateTime endTime,
            BigDecimal amount) {
    }
}
