package com.maidbooking.service.payment;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.PaymentType;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.processor.PaymentProcessor;
import com.maidbooking.service.payment.processor.PaymentProcessorFactory;
import com.maidbooking.model.response.PaymentGatewayResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentReconciliationJobTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentProcessorFactory processorFactory;

    @Mock
    private BookingPaymentService bookingPaymentService;

    @Mock
    private RefundPaymentService refundPaymentService;

    @Mock
    private PaymentProcessor processor;

    @InjectMocks
    private PaymentReconciliationJob reconciliationJob;

    private final Payment stuckPayment = new Payment();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(reconciliationJob, "reconcileOnlyOlderThan", Duration.ofMinutes(5));
        ReflectionTestUtils.setField(reconciliationJob, "maxPendingAge", Duration.ofMinutes(30));
        stuckPayment.setCreatedAt(LocalDateTime.now().minusMinutes(10));
        stuckPayment.setId(12L);
        stuckPayment.setAmount(BigDecimal.valueOf(500));
        stuckPayment.setMethod(PaymentMethod.UPI);
        stuckPayment.setStatus(PaymentStatus.PENDING);
        stuckPayment.setType(PaymentType.BOOKING);
        when(paymentRepository.findByStatusAndCreatedAtBefore(eq(PaymentStatus.PENDING), any())).thenReturn(List.of(stuckPayment));
        when(processorFactory.processorFor(PaymentMethod.UPI)).thenReturn(processor);
    }

    @Test
    void asksTheGatewayForTheStatusInsteadOfPayingAgain() {
        when(processor.fetchStatus(12L)).thenReturn(PaymentGatewayResponse.unknown());

        reconciliationJob.reconcileStuckPayments();

        verify(processor).fetchStatus(12L);
        verify(processor, never()).initiatePayment(any());
    }

    @Test
    void passesTheGatewayAnswerOnEvenWhenItIsStillPending() {
        PaymentGatewayResponse stillPending = PaymentGatewayResponse.unknown();
        when(processor.fetchStatus(12L)).thenReturn(stillPending);

        reconciliationJob.reconcileStuckPayments();

        verify(bookingPaymentService).completeBookingPayment(12L, stillPending);
    }

    @Test
    void completesAStuckRefundAsARefund() {
        PaymentGatewayResponse charged = new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-1");
        stuckPayment.setType(PaymentType.REFUND);
        when(processor.fetchStatus(12L)).thenReturn(charged);

        reconciliationJob.reconcileStuckPayments();

        verify(refundPaymentService).completeRefundPayment(12L, charged);
        verify(bookingPaymentService, never()).completeBookingPayment(any(), any());
    }

    @Test
    void leavesAPaymentStillPendingAfterTheMaxAgeForAPerson() {
        stuckPayment.setCreatedAt(LocalDateTime.now().minusMinutes(31));
        when(processor.fetchStatus(12L)).thenReturn(PaymentGatewayResponse.unknown());

        reconciliationJob.reconcileStuckPayments();

        verify(bookingPaymentService, never()).completeBookingPayment(any(), any());
        verify(refundPaymentService, never()).completeRefundPayment(any(), any());
    }

    @Test
    void savesTheAnswerOfAnOldPaymentTheGatewaySettled() {
        PaymentGatewayResponse charged = new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-2");
        stuckPayment.setCreatedAt(LocalDateTime.now().minusMinutes(31));
        when(processor.fetchStatus(12L)).thenReturn(charged);

        reconciliationJob.reconcileStuckPayments();

        verify(bookingPaymentService).completeBookingPayment(12L, charged);
    }
}
