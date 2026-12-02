package com.maidbooking.service.payment.processor.model.request;

import java.math.BigDecimal;

public class CardPaymentGatewayRequest extends PaymentGatewayRequest {

    public CardPaymentGatewayRequest(Long paymentId, BigDecimal amount) {
        super(paymentId, amount);
    }
}
