package com.maidbooking.model.request;

import com.maidbooking.model.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record MakePaymentRequest(

        @NotNull(message = "bookingPlanId is required")
        Long bookingPlanId,

        @NotNull(message = "method is required")
        PaymentMethod method) {
}
