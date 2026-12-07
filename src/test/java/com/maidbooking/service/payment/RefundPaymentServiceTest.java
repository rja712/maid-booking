package com.maidbooking.service.payment;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.PaymentType;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.payment.factory.PaymentProcessor;
import com.maidbooking.service.payment.factory.PaymentProcessorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundPaymentServiceTest {

    private static final Long PLAN_ID = 3L;
    private static final PaymentGatewayResponse CHARGED = new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-1");
    private static final PaymentGatewayResponse DECLINED = new PaymentGatewayResponse(PaymentStatus.FAILED, null);

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private PaymentProcessorFactory processorFactory;

    @Mock
    private PaymentProcessor processor;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private RefundPaymentService refundPaymentService;

    private final Refund refund = pendingRefund();

    @BeforeEach
    void setUp() {
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        lenient().when(refundRepository.findById(70L)).thenReturn(Optional.of(refund));
        lenient().when(refundRepository.updateStatusIfCurrent(70L, RefundStatus.PENDING, RefundStatus.PAYMENT_IN_PROGRESS)).thenReturn(1);
        lenient().when(refundRepository.findByPaymentId(50L)).thenReturn(Optional.of(refund));
        lenient().when(paymentRepository.save(any())).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(50L);
            return payment;
        });
    }

    @Test
    void processRefundCreatesSendsAndCompletesTheRefundPayment() {
        when(paymentRepository.findByBookingPlanIdAndTypeAndStatus(PLAN_ID, PaymentType.BOOKING, PaymentStatus.SUCCESS)).thenReturn(Optional.of(bookingPayment()));
        when(processorFactory.processorFor(PaymentMethod.CARD)).thenReturn(processor);
        when(processor.initiatePayment(any())).thenReturn(CHARGED);
        when(paymentRepository.findWithLockById(50L)).thenAnswer(invocation -> Optional.of(pendingRefundPayment()));

        refundPaymentService.processRefund(70L);

        InOrder order = inOrder(refundRepository, processor);
        order.verify(refundRepository).updateStatusIfCurrent(70L, RefundStatus.PENDING, RefundStatus.PAYMENT_IN_PROGRESS);
        order.verify(processor).initiatePayment(new PaymentGatewayRequest(50L, BigDecimal.valueOf(250)));
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.REFUNDED);
    }

    @Test
    void processRefundSkipsARefundAnotherPathAlreadyClaimed() {
        when(refundRepository.updateStatusIfCurrent(70L, RefundStatus.PENDING, RefundStatus.PAYMENT_IN_PROGRESS)).thenReturn(0);

        refundPaymentService.processRefund(70L);

        verify(processorFactory, never()).processorFor(any());
        verify(paymentRepository, never()).findWithLockById(any());
    }

    @Test
    void createsTheRefundPaymentAsRefundTypeWithTheOriginalMethod() {
        when(paymentRepository.findByBookingPlanIdAndTypeAndStatus(PLAN_ID, PaymentType.BOOKING, PaymentStatus.SUCCESS)).thenReturn(Optional.of(bookingPayment()));

        Payment refundPayment = refundPaymentService.createRefundPayment(70L).orElseThrow();

        assertThat(refundPayment.getType()).isEqualTo(PaymentType.REFUND);
        assertThat(refundPayment.getMethod()).isEqualTo(PaymentMethod.CARD);
        assertThat(refundPayment.getAmount()).isEqualByComparingTo("250");
        assertThat(refundPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(refund.getPaymentId()).isEqualTo(50L);
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.PAYMENT_IN_PROGRESS);
    }

    @Test
    void refundClaimedByAnotherRunIsSkippedQuietly() {
        when(refundRepository.updateStatusIfCurrent(70L, RefundStatus.PENDING, RefundStatus.PAYMENT_IN_PROGRESS)).thenReturn(0);

        Optional<Payment> refundPayment = refundPaymentService.createRefundPayment(70L);

        assertThat(refundPayment).isEmpty();
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void cannotCreateARefundPaymentWithoutASuccessfulPayment() {
        when(paymentRepository.findByBookingPlanIdAndTypeAndStatus(PLAN_ID, PaymentType.BOOKING, PaymentStatus.SUCCESS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> refundPaymentService.createRefundPayment(70L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("booking plan 3 has no successful payment to refund");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void successfulRefundMarksTheRefundRefunded() {
        Payment refundPayment = pendingRefundPayment();
        refund.setStatus(RefundStatus.PAYMENT_IN_PROGRESS);
        when(paymentRepository.findWithLockById(50L)).thenReturn(Optional.of(refundPayment));

        Payment result = refundPaymentService.completeRefundPayment(50L, CHARGED);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(result.getGatewayReference()).isEqualTo("MOCK-1");
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.REFUNDED);
    }

    @Test
    void declinedRefundGoesBackToPendingSoTheJobRetriesIt() {
        Payment refundPayment = pendingRefundPayment();
        refund.setStatus(RefundStatus.PAYMENT_IN_PROGRESS);
        when(paymentRepository.findWithLockById(50L)).thenReturn(Optional.of(refundPayment));

        Payment result = refundPaymentService.completeRefundPayment(50L, DECLINED);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.PENDING);
    }

    @Test
    void unknownOutcomeLeavesTheRefundInProgress() {
        Payment refundPayment = pendingRefundPayment();
        refund.setStatus(RefundStatus.PAYMENT_IN_PROGRESS);
        when(paymentRepository.findWithLockById(50L)).thenReturn(Optional.of(refundPayment));

        Payment result = refundPaymentService.completeRefundPayment(50L, PaymentGatewayResponse.unknown());

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.PAYMENT_IN_PROGRESS);
    }

    private Refund pendingRefund() {
        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setId(PLAN_ID);
        BookingVisit bookingVisit = new BookingVisit();
        bookingVisit.setId(11L);
        Refund pendingRefund = new Refund(bookingPlan, List.of(bookingVisit), BigDecimal.valueOf(250));
        pendingRefund.setId(70L);
        return pendingRefund;
    }

    private Payment bookingPayment() {
        Payment payment = new Payment();
        payment.setBookingPlanId(PLAN_ID);
        payment.setMethod(PaymentMethod.CARD);
        payment.setType(PaymentType.BOOKING);
        payment.setStatus(PaymentStatus.SUCCESS);
        return payment;
    }

    private Payment pendingRefundPayment() {
        Payment refundPayment = new Payment(bookingPayment(), BigDecimal.valueOf(250));
        refundPayment.setId(50L);
        return refundPayment;
    }
}
