package com.maidbooking.service.payment.processor.implementations;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.service.payment.processor.PaymentProcessor;
import com.maidbooking.service.payment.processor.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.request.UpiPaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.response.PaymentGatewayResponse;
import com.maidbooking.service.payment.processor.model.response.UpiPaymentGatewayResponse;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UpiPaymentProcessor extends PaymentProcessor {

    private final Map<Long, PaymentGatewayResponse> responseByPaymentId = new ConcurrentHashMap<>();

    @Override
    public PaymentMethod getPaymentMethod() {
        return PaymentMethod.UPI;
    }

    @Override
    public PaymentGatewayResponse initiatePayment(PaymentGatewayRequest request) {
        try {
            return responseByPaymentId.computeIfAbsent(request.getPaymentId(), paymentId -> {

                UpiPaymentGatewayRequest upiRequest = new UpiPaymentGatewayRequest(request.getPaymentId(), request.getAmount());
                return send(upiRequest);
            });
        } catch (RuntimeException exception) {
            return PaymentGatewayResponse.unknown();
        }
    }

    private UpiPaymentGatewayResponse send(UpiPaymentGatewayRequest upiRequest) {
        return new UpiPaymentGatewayResponse(PaymentStatus.SUCCESS, "UPI-" + UUID.randomUUID());
    }
}
