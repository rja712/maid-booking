package com.maidbooking.model.request;

import com.maidbooking.model.enums.PaymentMethod;

public record MakePaymentRequest(

        String planId,

        String bookingId,

        PaymentMethod method) {
}
