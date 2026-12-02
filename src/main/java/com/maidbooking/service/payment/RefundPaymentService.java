package com.maidbooking.service.payment;

import com.maidbooking.exception.NotFoundException;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.PaymentDirection;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class RefundPaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final TransactionTemplate transactionTemplate;

    public Payment createRefundPayment(Long refundId) {
        return transactionTemplate.execute(status -> {

            Refund refund = refundRepository.findById(refundId)
                    .orElseThrow(() -> new NotFoundException("refund " + refundId + " not found"));

            boolean isPending = refund.getStatus() == RefundStatus.PENDING;
            if (!isPending) {
                throw new IllegalStateException("refund " + refundId + " is " + refund.getStatus() + ", only PENDING refunds can be paid");
            }

            Payment inboundPayment = paymentRepository
                    .findByBookingPlanIdAndDirectionAndStatus(refund.getBookingPlanId(), PaymentDirection.INBOUND, PaymentStatus.SUCCESS)
                    .orElseThrow(() -> new IllegalStateException("booking plan " + refund.getBookingPlanId() + " has no successful payment to refund"));

            Payment refundPayment = paymentRepository.save(new Payment(inboundPayment, refund.getAmount()));
            refund.setPaymentId(refundPayment.getId());
            refund.setStatus(RefundStatus.PAYMENT_IN_PROGRESS);

            return refundPayment;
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
