package com.maidbooking.service.payment;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.factory.PaymentProcessorFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentReconciliationJob {

    private final PaymentRepository paymentRepository;
    private final PaymentProcessorFactory processorFactory;
    private final BookingPaymentService bookingPaymentService;
    private final RefundPaymentService refundPaymentService;

    @Value("${booking.payment.reconcile-only-older-than}")
    private Duration reconcileOnlyOlderThan;

    @Value("${booking.payment.max-pending-age}")
    private Duration maxPendingAge;

    @Scheduled(fixedDelayString = "${booking.payment.reconcile-interval}")
    public void reconcileStuckPayments() {

        LocalDateTime currentDataTime = LocalDateTime.now();

        LocalDateTime stuckBefore = currentDataTime.minus(reconcileOnlyOlderThan);
        LocalDateTime giveUpBefore = currentDataTime.minus(maxPendingAge);

        List<Payment> stuckPayments = paymentRepository.findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, stuckBefore);

        for (Payment payment : stuckPayments) {
            try {
                PaymentGatewayResponse gatewayResponse = processorFactory
                        .processorFor(payment.getMethod())
                        .fetchStatus(payment.getId());

                boolean isStillPending = gatewayResponse.status() == PaymentStatus.PENDING;
                boolean isTooOld = payment.getCreatedAt().isBefore(giveUpBefore);

                if (isStillPending && isTooOld) {
                    log.error("Payment pending too long, needs manual check. paymentId={}", payment.getId());
                } else {
                    switch (payment.getType()) {
                        case REFUND -> refundPaymentService.completeRefundPayment(payment.getId(), gatewayResponse);
                        case BOOKING -> bookingPaymentService.completeBookingPayment(payment.getId(), gatewayResponse);
                    }
                }
            } catch (RuntimeException exception) {
                log.warn("Reconcile failed. paymentId={}", payment.getId(), exception);
            }
        }
    }
}
