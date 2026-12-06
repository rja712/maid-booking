package com.maidbooking.service.payment;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.mapper.PaymentMapper;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.MakePaymentResponse;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.factory.PaymentProcessorFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BookingPaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingPlanRepository bookingPlanRepository;
    private final MaidRepository maidRepository;
    private final PaymentProcessorFactory processorFactory;
    private final PaymentMapper paymentMapper;
    private final TransactionTemplate transactionTemplate;
    private final LockProviderFactory lockProviderFactory;

    public MakePaymentResponse pay(String idempotencyKey, MakePaymentRequest request) {

        Optional<Payment> earlierPayment = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (earlierPayment.isPresent()) {
            return paymentMapper.toMakePaymentResponse(earlierPayment.get());
        }

        PaymentWrapper pendingPayment = createPendingBookingPayment(idempotencyKey, request);
        Payment payment = pendingPayment.payment();

        if (!pendingPayment.isNewlyCreated()) {
            return paymentMapper.toMakePaymentResponse(payment);
        }

        PaymentGatewayRequest gatewayRequest = new PaymentGatewayRequest(payment.getId(), payment.getAmount());

        PaymentGatewayResponse paymentGatewayResponse = processorFactory
                .processorFor(request.method())
                .initiatePayment(gatewayRequest);

        Payment completedPayment = completeBookingPayment(payment.getId(), paymentGatewayResponse);

        return paymentMapper.toMakePaymentResponse(completedPayment);
    }

    private PaymentWrapper createPendingBookingPayment(String idempotencyKey, MakePaymentRequest request) {

        Long maidId = findBookingPlan(request.bookingPlanId()).getMaidId();
        String lockKey = "maid:" + maidId;
        LockProvider lockProvider = lockProviderFactory.lockProvider();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> {

                lockMaidRow(maidId);

                Optional<Payment> earlierPayment = paymentRepository.findByIdempotencyKey(idempotencyKey);
                if (earlierPayment.isPresent()) {
                    return new PaymentWrapper(earlierPayment.get(), false);
                }

                BookingPlan bookingPlan = findBookingPlan(request.bookingPlanId());

                boolean isReserved = bookingPlan.getStatus() == BookingPlanStatus.RESERVED;
                if (!isReserved) {
                    throw new ConflictException("booking plan " + bookingPlan.getId() + " is " + bookingPlan.getStatus() + ", only RESERVED plans can be paid");
                }

                boolean isHoldExpired = bookingPlan.isHoldExpired(LocalDateTime.now());
                if (isHoldExpired) {
                    throw new ConflictException("booking plan " + bookingPlan.getId() + " hold expired at " + bookingPlan.getHoldExpiresAt() + ", please book again");
                }

                bookingPlan.setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);
                Payment payment = paymentRepository.save(new Payment(bookingPlan, request.method(), idempotencyKey));

                return new PaymentWrapper(payment, true);
            });
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    public Payment completeBookingPayment(Long paymentId, PaymentGatewayResponse paymentGatewayResponse) {
        return transactionTemplate.execute(status -> {

            Payment payment = paymentRepository
                    .findWithLockById(paymentId)
                    .orElseThrow(() -> new NotFoundException("payment " + paymentId + " not found"));

            boolean alreadyCompleted = payment.getStatus() != PaymentStatus.PENDING;
            boolean outcomeUnknown = paymentGatewayResponse.status() == PaymentStatus.PENDING;
            if (alreadyCompleted || outcomeUnknown) {
                return payment;
            }

            BookingPlan bookingPlan = findBookingPlan(payment.getBookingPlanId());

            if (paymentGatewayResponse.status() == PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setGatewayReference(paymentGatewayResponse.gatewayReference());
                bookingPlan.setStatus(BookingPlanStatus.CONFIRMED);
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                bookingPlan.setStatus(BookingPlanStatus.TERMINATED);
            }

            return payment;
        });
    }

    private void lockMaidRow(Long maidId) {
        maidRepository
                .findWithLockById(maidId)
                .orElseThrow(() -> new NotFoundException("maid " + maidId + " not found"));
    }

    private BookingPlan findBookingPlan(Long bookingPlanId) {
        return bookingPlanRepository
                .findById(bookingPlanId)
                .orElseThrow(() -> new NotFoundException("booking plan " + bookingPlanId + " not found"));
    }

    private record PaymentWrapper(Payment payment, boolean isNewlyCreated) {
    }
}
