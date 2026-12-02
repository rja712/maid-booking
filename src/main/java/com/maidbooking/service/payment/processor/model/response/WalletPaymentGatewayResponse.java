package com.maidbooking.service.payment.processor.model.response;

import com.maidbooking.model.enums.PaymentStatus;

public class WalletPaymentGatewayResponse extends PaymentGatewayResponse {

    public WalletPaymentGatewayResponse(PaymentStatus status, String gatewayReference) {
        super(status, gatewayReference);
    }
}
