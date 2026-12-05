package com.maidbooking.service.payment;

import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.PaymentDirection;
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
    private InboundPaymentService inboundPaymentService;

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
        stuckPayment.setId(12L);
        stuckPayment.setAmount(BigDecimal.valueOf(500));
        stuckPayment.setMethod(PaymentMethod.UPI);
        stuckPayment.setStatus(PaymentStatus.PENDING);
        stuckPayment.setDirection(PaymentDirection.INBOUND);
        when(paymentRepository.findByStatusAndCreatedAtBefore(eq(PaymentStatus.PENDING), any())).thenReturn(List.of(stuckPayment));
        when(processorFactory.processorFor(PaymentMethod.UPI)).thenReturn(processor);
    }

    @Test
    void sendsTheSamePaymentToTheGatewayAgain() {
        when(processor.initiatePayment(any())).thenReturn(PaymentGatewayResponse.unknown());

        reconciliationJob.reconcilePendingPayments();

        verify(processor).initiatePayment(new PaymentGatewayRequest(12L, BigDecimal.valueOf(500)));
    }

    @Test
    void passesTheGatewayAnswerOnEvenWhenItIsStillPending() {
        PaymentGatewayResponse stillPending = PaymentGatewayResponse.unknown();
        when(processor.initiatePayment(any())).thenReturn(stillPending);

        reconciliationJob.reconcilePendingPayments();

        verify(inboundPaymentService).completeInboundPayment(12L, stillPending);
    }

    @Test
    void completesAStuckRefundAsARefund() {
        PaymentGatewayResponse charged = new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-1");
        stuckPayment.setDirection(PaymentDirection.OUTBOUND);
        when(processor.initiatePayment(any())).thenReturn(charged);

        reconciliationJob.reconcilePendingPayments();

        verify(refundPaymentService).completeRefundPayment(12L, charged);
        verify(inboundPaymentService, never()).completeInboundPayment(any(), any());
    }
}
