package com.maidbooking.service.payment;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.LockProvider;
import com.maidbooking.lock.LockProviderFactory;
import com.maidbooking.mapper.PaymentMapper;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.response.MakePaymentResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.processor.PaymentProcessor;
import com.maidbooking.service.payment.processor.implementations.PaymentProcessorFactory;
import com.maidbooking.service.payment.processor.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.response.PaymentGatewayResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingPlanRepository bookingPlanRepository;
    private final PaymentProcessorFactory processorFactory;
    private final PaymentMapper paymentMapper;
    private final TransactionTemplate transactionTemplate;
    private final LockProviderFactory lockProviderFactory;

    public MakePaymentResponse pay(String idempotencyKey, MakePaymentRequest request) {

        Optional<Payment> earlierPayment = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (earlierPayment.isPresent()) {
            return paymentMapper.toMakePaymentResponse(earlierPayment.get());
        }

        Payment payment = createPendingPayment(idempotencyKey, request);
        PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(payment.getId(), payment.getAmount());
        PaymentGatewayResponse paymentGatewayResponse = processorFactory.processorFor(request.method()).initiatePayment(gatewayRequest);
        Payment completedPayment = completePayment(payment.getId(), paymentGatewayResponse);

        return paymentMapper.toMakePaymentResponse(completedPayment);
    }

    private Payment createPendingPayment(String idempotencyKey, MakePaymentRequest request) {

        String lockKey = "maid:" + findBookingPlan(request.bookingPlanId()).getMaidId();
        LockProvider lockProvider = lockProviderFactory.lockProvider();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> {

                BookingPlan bookingPlan = findBookingPlan(request.bookingPlanId());

                boolean isHeld = bookingPlan.getStatus() == BookingPlanStatus.HELD;
                if (!isHeld) {
                    throw new ConflictException("booking plan " + bookingPlan.getId() + " is " + bookingPlan.getStatus() + ", only HELD plans can be paid");
                }

                boolean isHoldExpired = bookingPlan.isHoldExpired(LocalDateTime.now());
                if (isHoldExpired) {
                    throw new ConflictException("booking plan " + bookingPlan.getId() + " hold expired at " + bookingPlan.getHoldExpiresAt() + ", please book again");
                }

                bookingPlan.setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);
                return paymentRepository.save(new Payment(bookingPlan, request.method(), idempotencyKey));
            });
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    public Payment completePayment(Long paymentId, PaymentGatewayResponse paymentGatewayResponse) {
        return transactionTemplate.execute(status -> {

            Payment payment = paymentRepository.findWithLockById(paymentId)
                    .orElseThrow(() -> new NotFoundException("payment " + paymentId + " not found"));

            boolean alreadyCompleted = payment.getStatus() != PaymentStatus.PENDING;
            boolean outcomeUnknown = paymentGatewayResponse.getStatus() == PaymentStatus.PENDING;
            if (alreadyCompleted || outcomeUnknown) {
                return payment;
            }

            BookingPlan bookingPlan = findBookingPlan(payment.getBookingPlanId());

            if (paymentGatewayResponse.getStatus() == PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setGatewayReference(paymentGatewayResponse.getGatewayReference());
                bookingPlan.setStatus(BookingPlanStatus.CONFIRMED);
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                bookingPlan.setStatus(BookingPlanStatus.HELD);
            }

            return payment;
        });
    }

    private BookingPlan findBookingPlan(Long bookingPlanId) {
        return bookingPlanRepository
                .findById(bookingPlanId)
                .orElseThrow(() -> new NotFoundException("booking plan " + bookingPlanId + " not found"));
    }
}
