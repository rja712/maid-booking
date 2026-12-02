package com.maidbooking.service.payment.processor.implementations;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.service.payment.processor.PaymentProcessor;
import com.maidbooking.service.payment.processor.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.request.WalletPaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.response.PaymentGatewayResponse;
import com.maidbooking.service.payment.processor.model.response.WalletPaymentGatewayResponse;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WalletPaymentProcessor extends PaymentProcessor {

    private final Map<Long, PaymentGatewayResponse> responseByPaymentId = new ConcurrentHashMap<>();

    @Override
    public PaymentMethod getPaymentMethod() {
        return PaymentMethod.WALLET;
    }

    @Override
    public PaymentGatewayResponse initiatePayment(PaymentGatewayRequest request) {
        try {
            return responseByPaymentId.computeIfAbsent(request.getPaymentId(), paymentId -> {

                WalletPaymentGatewayRequest walletRequest = new WalletPaymentGatewayRequest(request.getPaymentId(), request.getAmount());
                return send(walletRequest);
            });
        } catch (RuntimeException exception) {
            return PaymentGatewayResponse.unknown();
        }
    }

    private WalletPaymentGatewayResponse send(WalletPaymentGatewayRequest walletRequest) {
        return new WalletPaymentGatewayResponse(PaymentStatus.SUCCESS, "WALLET-" + UUID.randomUUID());
    }
}
