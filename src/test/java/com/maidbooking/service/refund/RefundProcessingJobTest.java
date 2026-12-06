package com.maidbooking.service.refund;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.payment.RefundPaymentService;
import com.maidbooking.service.payment.processor.PaymentProcessor;
import com.maidbooking.service.payment.processor.PaymentProcessorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundProcessingJobTest {

    private static final PaymentGatewayResponse CHARGED = new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-1");

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private RefundPaymentService refundPaymentService;

    @Mock
    private PaymentProcessorFactory processorFactory;

    @Mock
    private PaymentProcessor processor;

    @InjectMocks
    private RefundProcessingJob refundProcessingJob;

    private final Refund refund = pendingRefund();

    @BeforeEach
    void setUp() {
        lenient().when(refundRepository.findByStatus(RefundStatus.PENDING)).thenReturn(List.of(refund));
        lenient().when(processorFactory.processorFor(PaymentMethod.CARD)).thenReturn(processor);
        lenient().when(processor.initiatePayment(any())).thenReturn(CHARGED);
    }

    @Test
    void createsSendsAndCompletesTheRefundPayment() {
        when(refundPaymentService.createRefundPayment(70L)).thenReturn(Optional.of(refundPayment()));

        refundProcessingJob.processPendingRefunds();

        InOrder order = inOrder(refundPaymentService, processor);
        order.verify(refundPaymentService).createRefundPayment(70L);
        order.verify(processor).initiatePayment(new PaymentGatewayRequest(50L, BigDecimal.valueOf(250)));
        order.verify(refundPaymentService).completeRefundPayment(50L, CHARGED);
    }

    @Test
    void skipsARefundAnotherRunAlreadyClaimed() {
        when(refundPaymentService.createRefundPayment(70L)).thenReturn(Optional.empty());

        refundProcessingJob.processPendingRefunds();

        verify(processor, never()).initiatePayment(any());
        verify(refundPaymentService, never()).completeRefundPayment(any(), any());
    }

    @Test
    void skipsARefundThatCannotBePaidAndTriesAgainNextRun() {
        when(refundPaymentService.createRefundPayment(70L)).thenThrow(new IllegalStateException("booking plan 3 has no successful payment to refund"));

        refundProcessingJob.processPendingRefunds();

        verify(processor, never()).initiatePayment(any());
        verify(refundPaymentService, never()).completeRefundPayment(any(), any());
    }

    private Refund pendingRefund() {
        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setId(3L);
        BookingVisit bookingVisit = new BookingVisit();
        bookingVisit.setId(11L);
        Refund pendingRefund = new Refund(bookingPlan, bookingVisit, BigDecimal.valueOf(250));
        pendingRefund.setId(70L);
        return pendingRefund;
    }

    private Payment refundPayment() {
        Payment payment = new Payment();
        payment.setId(50L);
        payment.setMethod(PaymentMethod.CARD);
        payment.setAmount(BigDecimal.valueOf(250));
        return payment;
    }
}
