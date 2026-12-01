package com.maidbooking.model.response;

import com.maidbooking.model.enums.CancellationScope;

import java.math.BigDecimal;

public record CancellationResponse(

        Long id,

        Long planId,

        Long bookingId,

        CancellationScope scope,

        BigDecimal refundAmount) {
}
