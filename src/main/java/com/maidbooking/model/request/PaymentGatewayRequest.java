package com.maidbooking.model.request;

import java.math.BigDecimal;

public record PaymentGatewayRequest(
        Long paymentId,
        BigDecimal amount) {
}
