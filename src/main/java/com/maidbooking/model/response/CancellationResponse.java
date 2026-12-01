package com.maidbooking.model.response;

import com.maidbooking.model.enums.CancellationScope;

import java.math.BigDecimal;

public record CancellationResponse(
        String id,
        String bookingId,
        String occurrenceId,
        CancellationScope scope,
        BigDecimal refundAmount) {
}
