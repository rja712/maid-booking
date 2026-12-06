package com.maidbooking.service.payment;

import com.maidbooking.exception.NotFoundException;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.PaymentType;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.payment.factory.PaymentProcessorFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefundPaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PaymentProcessorFactory processorFactory;
    private final TransactionTemplate transactionTemplate;

    public void processRefund(Long refundId) {

        Optional<Payment> createdRefundPayment = createRefundPayment(refundId);
        if (createdRefundPayment.isEmpty()) {
            return;
        }

        Payment refundPayment = createdRefundPayment.get();
        PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(refundPayment.getId(), refundPayment.getAmount());

        PaymentGatewayResponse paymentGatewayResponse = processorFactory
                .processorFor(refundPayment.getMethod())
                .initiatePayment(gatewayRequest);

        completeRefundPayment(refundPayment.getId(), paymentGatewayResponse);
    }

    public Optional<Payment> createRefundPayment(Long refundId) {
        return transactionTemplate.execute(status -> {

            Refund refund = refundRepository.findById(refundId)
                    .orElseThrow(() -> new NotFoundException("refund " + refundId + " not found"));

            int claimedRows = refundRepository.updateStatusIfCurrent(refundId, RefundStatus.PENDING, RefundStatus.PAYMENT_IN_PROGRESS);

            if (claimedRows == 0) {
                log.debug("Refund already claimed. refundId={}", refundId);
                return Optional.empty();
            }

            Payment bookingPayment = paymentRepository
                    .findByBookingPlanIdAndTypeAndStatus(refund.getBookingPlanId(), PaymentType.BOOKING, PaymentStatus.SUCCESS)
                    .orElseThrow(() -> new IllegalStateException("booking plan " + refund.getBookingPlanId() + " has no successful payment to refund"));

            Payment refundPayment = paymentRepository.save(new Payment(bookingPayment, refund.getAmount()));
            refund.setPaymentId(refundPayment.getId());
            refund.setStatus(RefundStatus.PAYMENT_IN_PROGRESS);

            return Optional.of(refundPayment);
        });
    }

    public Payment completeRefundPayment(Long paymentId, PaymentGatewayResponse paymentGatewayResponse) {
        return transactionTemplate.execute(status -> {

            Payment payment = paymentRepository
                    .findWithLockById(paymentId)
                    .orElseThrow(() -> new NotFoundException("payment " + paymentId + " not found"));

            boolean alreadyCompleted = payment.getStatus() != PaymentStatus.PENDING;
            boolean outcomeUnknown = paymentGatewayResponse.status() == PaymentStatus.PENDING;
            if (alreadyCompleted || outcomeUnknown) {
                return payment;
            }

            Refund refund = refundRepository.findByPaymentId(paymentId)
                    .orElseThrow(() -> new NotFoundException("refund for payment " + paymentId + " not found"));

            if (paymentGatewayResponse.status() == PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setGatewayReference(paymentGatewayResponse.gatewayReference());
                refund.setStatus(RefundStatus.REFUNDED);
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                refund.setStatus(RefundStatus.PENDING);
            }

            return payment;
        });
    }
}
