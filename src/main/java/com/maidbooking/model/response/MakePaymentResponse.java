package com.maidbooking.model.response;

import com.maidbooking.model.enums.PaymentStatus;

import java.math.BigDecimal;

public record MakePaymentResponse(
        Long id,
        BigDecimal amount,
        PaymentStatus status) {
}
