package com.maidbooking.service.payment.processor;

import com.maidbooking.mock.MockPaymentGateway;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import org.springframework.stereotype.Component;

@Component
public class WalletPaymentProcessor extends PaymentProcessor {

    @Override
    public PaymentMethod getPaymentMethod() {
        return PaymentMethod.WALLET;
    }

    @Override
    public PaymentGatewayResponse initiatePayment(PaymentGatewayRequest request) {
        return MockPaymentGateway.initiatePayment(request);
    }

    @Override
    public PaymentGatewayResponse fetchStatus(Long paymentId) {
        return MockPaymentGateway.checkStatus(paymentId);
    }
}
