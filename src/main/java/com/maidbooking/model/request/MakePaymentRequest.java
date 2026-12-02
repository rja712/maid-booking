package com.maidbooking.model.request;

import com.maidbooking.model.enums.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record MakePaymentRequest(

        @NotNull(message = "bookingPlanId is required")
        @Schema(example = "4")
        Long bookingPlanId,

        @NotNull(message = "method is required")
        @Schema(example = "UPI")
        PaymentMethod method) {
}
