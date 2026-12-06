package com.maidbooking.mock;

import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class MockPaymentGatewayTest {

    private static final AtomicLong PAYMENT_ID = new AtomicLong(900_000L);

    @Test
    void answersSuccessFailedOrPending() {
        PaymentGatewayResponse response = MockPaymentGateway.initiatePayment(newRequest());

        assertThat(response.status()).isIn(PaymentStatus.SUCCESS, PaymentStatus.FAILED, PaymentStatus.PENDING);
    }

    @Test
    void successIsRepeatedForTheSamePayment() {
        PaymentGatewayRequest request = newRequest();
        PaymentGatewayResponse success = askUntil(request, PaymentStatus.SUCCESS);

        PaymentGatewayResponse retry = MockPaymentGateway.initiatePayment(request);

        assertThat(retry).isEqualTo(success);
    }

    @Test
    void failedPaymentAskedAgainCanStillSucceed() {
        PaymentGatewayRequest request = firstFailedPayment();

        PaymentGatewayResponse retry = askUntil(request, PaymentStatus.SUCCESS);

        assertThat(retry.status()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void successCarriesAGatewayReference() {
        PaymentGatewayResponse success = askUntilSuccess();

        assertThat(success.gatewayReference()).startsWith("MOCK-");
    }

    @Test
    void statusOfAPaymentTheGatewayNeverSawIsFailed() {
        PaymentGatewayResponse status = MockPaymentGateway.checkStatus(PAYMENT_ID.incrementAndGet());

        assertThat(status.status()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void statusOfAChargedPaymentIsTheSameSuccess() {
        PaymentGatewayRequest request = newRequest();
        PaymentGatewayResponse success = askUntil(request, PaymentStatus.SUCCESS);

        PaymentGatewayResponse status = MockPaymentGateway.checkStatus(request.paymentId());

        assertThat(status).isEqualTo(success);
    }

    @Test
    void statusOfAPendingPaymentIsSettled() {
        PaymentGatewayRequest request = firstPendingPayment();

        PaymentGatewayResponse status = MockPaymentGateway.checkStatus(request.paymentId());

        assertThat(status.status()).isIn(PaymentStatus.SUCCESS, PaymentStatus.FAILED);
    }

    @Test
    void checkingStatusNeverChargesAgain() {
        PaymentGatewayRequest request = firstPendingPayment();
        PaymentGatewayResponse settled = MockPaymentGateway.checkStatus(request.paymentId());

        PaymentGatewayResponse checkedAgain = MockPaymentGateway.checkStatus(request.paymentId());

        assertThat(checkedAgain).isEqualTo(settled);
    }

    private PaymentGatewayRequest firstPendingPayment() {
        PaymentGatewayRequest request = newRequest();
        while (MockPaymentGateway.initiatePayment(request).status() != PaymentStatus.PENDING) {
            request = newRequest();
        }
        return request;
    }

    private PaymentGatewayResponse askUntil(PaymentGatewayRequest request, PaymentStatus wantedStatus) {
        PaymentGatewayResponse response = MockPaymentGateway.initiatePayment(request);
        while (response.status() != wantedStatus) {
            response = MockPaymentGateway.initiatePayment(request);
        }
        return response;
    }

    private PaymentGatewayRequest firstFailedPayment() {
        PaymentGatewayRequest request = newRequest();
        while (MockPaymentGateway.initiatePayment(request).status() != PaymentStatus.FAILED) {
            request = newRequest();
        }
        return request;
    }

    private PaymentGatewayResponse askUntilSuccess() {
        PaymentGatewayResponse response = MockPaymentGateway.initiatePayment(newRequest());
        while (response.status() != PaymentStatus.SUCCESS) {
            response = MockPaymentGateway.initiatePayment(newRequest());
        }
        return response;
    }

    private PaymentGatewayRequest newRequest() {
        return new PaymentGatewayRequest(PAYMENT_ID.incrementAndGet(), BigDecimal.TEN);
    }
}
