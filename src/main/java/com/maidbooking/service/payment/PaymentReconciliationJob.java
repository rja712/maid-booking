package com.maidbooking.service.payment;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.PaymentDirection;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.processor.PaymentProcessorFactory;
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
    private final InboundPaymentService inboundPaymentService;
    private final RefundPaymentService refundPaymentService;

    @Value("${booking.payment.reconcile-only-older-than}")
    private Duration reconcileOnlyOlderThan;

    @Scheduled(fixedDelayString = "${booking.payment.reconcile-interval}")
    public void reconcileStuckPayments() {

        LocalDateTime stuckBefore = LocalDateTime.now().minus(reconcileOnlyOlderThan);
        List<Payment> stuckPayments = paymentRepository.findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, stuckBefore);

        for (Payment payment : stuckPayments) {
            try {
                PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(payment.getId(), payment.getAmount());
                PaymentGatewayResponse paymentGatewayResponse = processorFactory
                        .processorFor(payment.getMethod())
                        .initiatePayment(gatewayRequest);

                boolean isRefund = payment.getDirection() == PaymentDirection.OUTBOUND;
                if (isRefund) {
                    refundPaymentService.completeRefundPayment(payment.getId(), paymentGatewayResponse);
                } else {
                    inboundPaymentService.completeInboundPayment(payment.getId(), paymentGatewayResponse);
                }
            } catch (RuntimeException exception) {
                log.warn("could not reconcile payment {}, will retry on next run", payment.getId(), exception);
            }
        }
    }
}
