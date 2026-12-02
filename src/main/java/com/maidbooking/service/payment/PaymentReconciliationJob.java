package com.maidbooking.service.payment;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.processor.implementations.PaymentProcessorFactory;
import com.maidbooking.service.payment.processor.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.response.PaymentGatewayResponse;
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
    private final PaymentService paymentService;

    @Value("${booking.payment.stuck-after}")
    private Duration stuckAfter;

    @Scheduled(fixedDelayString = "${booking.payment.reconcile-interval}")
    public void reconcileStuckPayments() {

        LocalDateTime stuckBefore = LocalDateTime.now().minus(stuckAfter);
        List<Payment> stuckPayments = paymentRepository.findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, stuckBefore);

        for (Payment payment : stuckPayments) {
            try {
                PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(payment.getId(), payment.getAmount());
                PaymentGatewayResponse paymentGatewayResponse = processorFactory.processorFor(payment.getMethod()).initiatePayment(gatewayRequest);
                paymentService.completePayment(payment.getId(), paymentGatewayResponse);
            } catch (RuntimeException exception) {
                log.warn("could not reconcile payment {}, will retry on next run", payment.getId(), exception);
            }
        }
    }
}
