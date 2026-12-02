package com.maidbooking.service.payment.processor.model.request;

import java.math.BigDecimal;

public class WalletPaymentGatewayRequest extends PaymentGatewayRequest {

    public WalletPaymentGatewayRequest(Long paymentId, BigDecimal amount) {
        super(paymentId, amount);
    }
}
