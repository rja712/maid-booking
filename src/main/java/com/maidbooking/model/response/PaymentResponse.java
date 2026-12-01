package com.maidbooking.model.response;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;

import java.math.BigDecimal;

public record PaymentResponse(

        String id,

        String planId,

        String bookingId,

        PaymentMethod method,

        BigDecimal amount,

        PaymentStatus status) {
}
