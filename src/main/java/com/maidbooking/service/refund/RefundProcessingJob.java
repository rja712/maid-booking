package com.maidbooking.service.refund;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.payment.RefundPaymentService;
import com.maidbooking.service.payment.processor.PaymentProcessorFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefundProcessingJob {

    private final RefundRepository refundRepository;
    private final RefundPaymentService refundPaymentService;
    private final PaymentProcessorFactory processorFactory;

    @Scheduled(fixedDelayString = "${booking.refund.job-interval}")
    public void processPendingRefunds() {

        List<Refund> pendingRefunds = refundRepository.findByStatus(RefundStatus.PENDING);

        for (Refund refund : pendingRefunds) {
            try {
                Payment refundPayment = refundPaymentService.createRefundPayment(refund.getId());
                PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(refundPayment.getId(), refundPayment.getAmount());
                PaymentGatewayResponse paymentGatewayResponse = processorFactory.processorFor(refundPayment.getMethod()).initiatePayment(gatewayRequest);
                refundPaymentService.completeRefundPayment(refundPayment.getId(), paymentGatewayResponse);
            } catch (RuntimeException exception) {
                log.warn("could not process refund {}, will retry on next run", refund.getId(), exception);
            }
        }
    }
}
