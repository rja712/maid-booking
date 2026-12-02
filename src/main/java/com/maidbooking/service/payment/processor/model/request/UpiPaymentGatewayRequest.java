package com.maidbooking.service.payment.processor.model.request;

import java.math.BigDecimal;

public class UpiPaymentGatewayRequest extends PaymentGatewayRequest {

    public UpiPaymentGatewayRequest(Long paymentId, BigDecimal amount) {
        super(paymentId, amount);
    }
}
