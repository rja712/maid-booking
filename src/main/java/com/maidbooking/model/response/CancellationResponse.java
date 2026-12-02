package com.maidbooking.model.response;

import com.maidbooking.model.enums.CancellationScope;

import java.math.BigDecimal;

public record CancellationResponse(

        Long id,

        Long bookingPlanId,

        Long bookingVisitId,

        CancellationScope scope,

        BigDecimal refundAmount) {
}
