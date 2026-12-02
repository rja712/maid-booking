package com.maidbooking.service.payment.processor;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.service.payment.processor.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.response.PaymentGatewayResponse;

public abstract class PaymentProcessor {

    public abstract PaymentMethod getPaymentMethod();

    public abstract PaymentGatewayResponse initiatePayment(PaymentGatewayRequest request);
}

