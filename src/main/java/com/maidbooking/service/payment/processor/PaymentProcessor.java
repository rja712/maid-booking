package com.maidbooking.service.payment.processor;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;

public abstract class PaymentProcessor {

    public abstract PaymentMethod getPaymentMethod();

    public abstract PaymentGatewayResponse initiatePayment(PaymentGatewayRequest request);

    public abstract PaymentGatewayResponse checkStatus(Long paymentId);
}

