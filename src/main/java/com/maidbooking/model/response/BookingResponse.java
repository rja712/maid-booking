package com.maidbooking.model.response;

import com.maidbooking.model.enums.BookingPlanStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long id,
        BookingPlanStatus status,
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
