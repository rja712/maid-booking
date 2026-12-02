package com.maidbooking.service.payment.processor.model.response;

import com.maidbooking.model.enums.PaymentStatus;

public class CardPaymentGatewayResponse extends PaymentGatewayResponse {

    public CardPaymentGatewayResponse(PaymentStatus status, String gatewayReference) {
        super(status, gatewayReference);
    }
}
