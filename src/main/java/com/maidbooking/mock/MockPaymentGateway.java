package com.maidbooking.mock;

import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import lombok.experimental.UtilityClass;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@UtilityClass
public class MockPaymentGateway {

    private static final Map<Long, PaymentGatewayResponse> savedResponses = new ConcurrentHashMap<>();

    public static PaymentGatewayResponse initiatePayment(PaymentGatewayRequest request) {

        PaymentGatewayResponse savedResponse = savedResponses.get(request.paymentId());
        if (savedResponse != null && savedResponse.status() == PaymentStatus.SUCCESS) {
            return savedResponse;
        }

        PaymentGatewayResponse response = randomResponse();
        savedResponses.put(request.paymentId(), response);
        return response;
    }

    public static PaymentGatewayResponse checkStatus(Long paymentId) {

        PaymentGatewayResponse savedResponse = savedResponses.get(paymentId);

        boolean isUnknownPayment = savedResponse == null;
        if (isUnknownPayment) {
            return new PaymentGatewayResponse(PaymentStatus.FAILED, null);
        }

        boolean isStillPending = savedResponse.status() == PaymentStatus.PENDING;
        if (!isStillPending) {
            return savedResponse;
        }

        PaymentGatewayResponse settledResponse = settledResponse();
        savedResponses.put(paymentId, settledResponse);
        return settledResponse;
    }

    private static PaymentGatewayResponse settledResponse() {

        int roll = ThreadLocalRandom.current().nextInt(9);

        if (roll < 8) {
            return new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-" + UUID.randomUUID());
        }

        return new PaymentGatewayResponse(PaymentStatus.FAILED, null);
    }

    private static PaymentGatewayResponse randomResponse() {

        int roll = ThreadLocalRandom.current().nextInt(10);

        if (roll < 8) {
            return new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-" + UUID.randomUUID());
        }

        if (roll == 8) {
            return new PaymentGatewayResponse(PaymentStatus.FAILED, null);
        }

        return new PaymentGatewayResponse(PaymentStatus.PENDING, null);
    }
}
