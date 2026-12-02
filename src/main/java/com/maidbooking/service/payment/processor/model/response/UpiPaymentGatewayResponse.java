package com.maidbooking.service.payment.processor.model.response;

import com.maidbooking.model.enums.PaymentStatus;

public class UpiPaymentGatewayResponse extends PaymentGatewayResponse {

    public UpiPaymentGatewayResponse(PaymentStatus status, String gatewayReference) {
        super(status, gatewayReference);
    }
}
