package com.maidbooking.model.request;

import com.maidbooking.model.enums.PaymentMethod;

public record MakePaymentRequest(

        Long bookingPlanId,

        Long bookingVisitId,

        PaymentMethod method) {
}
