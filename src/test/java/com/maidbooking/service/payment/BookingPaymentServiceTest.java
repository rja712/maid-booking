package com.maidbooking.service.payment;

import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.mapper.PaymentMapper;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.response.MakePaymentResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.factory.PaymentProcessor;
import com.maidbooking.service.payment.factory.PaymentProcessorFactory;
import com.maidbooking.model.response.PaymentGatewayResponse;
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
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingPaymentServiceTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final String IDEMPOTENCY_KEY = "key-1";
    private static final PaymentGatewayResponse CHARGED = new PaymentGatewayResponse(PaymentStatus.SUCCESS, "UPI-1");
    private static final PaymentGatewayResponse DECLINED = new PaymentGatewayResponse(PaymentStatus.FAILED, null);

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BookingPlanRepository bookingPlanRepository;

    @Mock
    private MaidRepository maidRepository;

    @Mock
    private PaymentProcessorFactory processorFactory;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private PaymentProcessor processor;

    @Mock
    private LockProviderFactory lockProviderFactory;

    @Mock
    private LockProvider lockProvider;

    @InjectMocks
    private BookingPaymentService bookingPaymentService;

    private final MakePaymentRequest request = new MakePaymentRequest(3L, PaymentMethod.UPI);
    private final MakePaymentResponse response = new MakePaymentResponse(12L, BigDecimal.valueOf(500), PaymentStatus.SUCCESS);

    private Payment savedPayment;

    @BeforeEach
    void setUp() {
        lenient().when(lockProviderFactory.lockProvider()).thenReturn(lockProvider);
        lenient().when(maidRepository.findWithLockById(any())).thenReturn(Optional.of(new Maid()));
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
    }

    @Test
    void savesPendingPaymentAndReleasesMaidBeforeCharging() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 300);
        givenNewPaymentFor(bookingPlan, CHARGED);

        bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        InOrder order = inOrder(lockProvider, paymentRepository, processor);
        order.verify(lockProvider).lock("maid:1");
        order.verify(paymentRepository).save(any());
        order.verify(lockProvider).unlock("maid:1");
        order.verify(processor).initiatePayment(new PaymentGatewayRequest(12L, BigDecimal.valueOf(500)));
    }

    @Test
    void sameKeyArrivingWhileAnotherPayIsRunningReturnsThatPaymentWithoutCharging() {
        Payment earlierPayment = new Payment();
        earlierPayment.setId(12L);
        earlierPayment.setStatus(PaymentStatus.PENDING);
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.empty(), Optional.of(earlierPayment));
        when(bookingPlanRepository.findById(3L)).thenReturn(Optional.of(planWithVisitsCosting(200, 300)));
        when(paymentMapper.toMakePaymentResponse(earlierPayment)).thenReturn(response);

        MakePaymentResponse result = bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        assertThat(result).isSameAs(response);
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(processorFactory);
        verify(lockProvider).unlock("maid:1");
    }

    @Test
    void reservedPaymentHoldsKeyAmountAndMethod() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 300);
        givenNewPaymentFor(bookingPlan, PaymentGatewayResponse.unknown());

        bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        assertThat(savedPayment.getBookingPlanId()).isEqualTo(3L);
        assertThat(savedPayment.getAmount()).isEqualByComparingTo("500");
        assertThat(savedPayment.getMethod()).isEqualTo(PaymentMethod.UPI);
        assertThat(savedPayment.getIdempotencyKey()).isEqualTo(IDEMPOTENCY_KEY);
    }

    @Test
    void successfulChargeConfirmsPlan() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 300);
        givenNewPaymentFor(bookingPlan, CHARGED);

        MakePaymentResponse result = bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        assertThat(result).isSameAs(response);
        assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(savedPayment.getGatewayReference()).isEqualTo("UPI-1");
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
    }

    @Test
    void declinedChargeFailsPaymentAndTerminatesPlan() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        givenNewPaymentFor(bookingPlan, DECLINED);

        bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.TERMINATED);
    }

    @Test
    void unknownOutcomeKeepsPaymentPendingAndPlanInProgress() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        givenNewPaymentFor(bookingPlan, PaymentGatewayResponse.unknown());

        bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.PAYMENT_IN_PROGRESS);
    }

    @Test
    void completeBookingPaymentIgnoresPaymentThatIsAlreadyCompleted() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        Payment payment = new Payment(bookingPlan, PaymentMethod.UPI, IDEMPOTENCY_KEY);
        payment.setStatus(PaymentStatus.SUCCESS);
        when(paymentRepository.findWithLockById(12L)).thenReturn(Optional.of(payment));

        Payment result = bookingPaymentService.completeBookingPayment(12L, DECLINED);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verifyNoInteractions(bookingPlanRepository);
    }

    @Test
    void returnsTheEarlierPaymentWhenTheSameKeyComesBack() {
        Payment earlierPayment = new Payment(planWithVisitsCosting(200, 300), PaymentMethod.UPI, IDEMPOTENCY_KEY);
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(earlierPayment));
        when(paymentMapper.toMakePaymentResponse(earlierPayment)).thenReturn(response);

        MakePaymentResponse result = bookingPaymentService.pay(IDEMPOTENCY_KEY, request);

        assertThat(result).isSameAs(response);
        verifyNoInteractions(processorFactory, lockProvider);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void rejectsPlanThatIsAlreadyPaid() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        bookingPlan.setStatus(BookingPlanStatus.CONFIRMED);
        givenNoEarlierPaymentFor(bookingPlan);

        assertThatThrownBy(() -> bookingPaymentService.pay(IDEMPOTENCY_KEY, request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("booking plan 3 is CONFIRMED, only RESERVED plans can be paid");
        verifyNoInteractions(processor);
    }

    @Test
    void rejectsPlanWhosePaymentIsAlreadyInProgress() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        bookingPlan.setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);
        givenNoEarlierPaymentFor(bookingPlan);

        assertThatThrownBy(() -> bookingPaymentService.pay(IDEMPOTENCY_KEY, request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("booking plan 3 is PAYMENT_IN_PROGRESS, only RESERVED plans can be paid");
        verifyNoInteractions(processor);
    }

    @Test
    void rejectsPlanWhoseHoldHasExpired() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        bookingPlan.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        givenNoEarlierPaymentFor(bookingPlan);

        assertThatThrownBy(() -> bookingPaymentService.pay(IDEMPOTENCY_KEY, request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("booking plan 3 hold expired at " + bookingPlan.getHoldExpiresAt() + ", please book again");
        verifyNoInteractions(processor);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void unlocksTheMaidWhenReservationFails() {
        BookingPlan bookingPlan = planWithVisitsCosting(200);
        bookingPlan.setStatus(BookingPlanStatus.CONFIRMED);
        givenNoEarlierPaymentFor(bookingPlan);

        assertThatThrownBy(() -> bookingPaymentService.pay(IDEMPOTENCY_KEY, request)).isInstanceOf(ConflictException.class);
        verify(lockProvider).unlock("maid:1");
    }

    @Test
    void failsWhenPlanDoesNotExistWithoutLocking() {
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(bookingPlanRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingPaymentService.pay(IDEMPOTENCY_KEY, request))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("booking plan 3 not found");
        verifyNoInteractions(lockProvider, transactionTemplate);
    }

    private void givenNoEarlierPaymentFor(BookingPlan bookingPlan) {
        when(paymentRepository.findByIdempotencyKey(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(bookingPlanRepository.findById(3L)).thenReturn(Optional.of(bookingPlan));
    }

    private void givenNewPaymentFor(BookingPlan bookingPlan, PaymentGatewayResponse paymentGatewayResponse) {
        givenNoEarlierPaymentFor(bookingPlan);
        when(processorFactory.processorFor(PaymentMethod.UPI)).thenReturn(processor);
        lenient().when(processor.initiatePayment(any())).thenReturn(paymentGatewayResponse);
        when(paymentRepository.save(any())).thenAnswer(invocation -> {
            savedPayment = invocation.getArgument(0);
            savedPayment.setId(12L);
            return savedPayment;
        });
        when(paymentRepository.findWithLockById(12L)).thenAnswer(invocation -> Optional.of(savedPayment));
        when(paymentMapper.toMakePaymentResponse(any())).thenReturn(response);
    }

    private BookingPlan planWithVisitsCosting(int... amounts) {
        List<BookingVisit> visits = new ArrayList<>();
        for (int day = 0; day < amounts.length; day++) {
            visits.add(new BookingVisit(MONDAY_10_AM.plusDays(day), 60, BigDecimal.valueOf(amounts[day])));
        }
        BookMaidRequest bookMaidRequest = new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.RECURRING, MONDAY_10_AM, 60, "0 0 10 * * *", LocalDate.of(2027, 1, 8));
        BookingPlan bookingPlan = new BookingPlan(bookMaidRequest, "0 0 10 * * *", MONDAY_10_AM.toLocalDate(), LocalDate.of(2027, 1, 8), visits, Duration.ofMinutes(15));
        bookingPlan.setId(3L);
        return bookingPlan;
    }
}
