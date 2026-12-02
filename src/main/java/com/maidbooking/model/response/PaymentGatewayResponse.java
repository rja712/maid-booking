package com.maidbooking.model.response;

import com.maidbooking.model.enums.PaymentStatus;

public record PaymentGatewayResponse(
        PaymentStatus status,
        String gatewayReference) {

    public static PaymentGatewayResponse unknown() {
        return new PaymentGatewayResponse(PaymentStatus.PENDING, null);
    }
}
