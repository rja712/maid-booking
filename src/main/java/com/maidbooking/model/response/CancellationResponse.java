package com.maidbooking.model.response;

import com.maidbooking.model.enums.CancellationScope;

import java.math.BigDecimal;

public record CancellationResponse(

        String id,

        String planId,

        String bookingId,

        CancellationScope scope,

        BigDecimal refundAmount) {
}
