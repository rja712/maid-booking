package com.maidbooking.service.cancellation;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.CancellationScope;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancelBookingResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.refund.factory.RefundPolicy;
import com.maidbooking.service.refund.factory.RefundPolicyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CancellationServiceTest {

    private static final Long PLAN_ID = 3L;
    private static final String LOCK_KEY = "maid:1";

    @Mock
    private BookingPlanRepository bookingPlanRepository;

    @Mock
    private MaidRepository maidRepository;

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private RefundPolicyFactory refundPolicyFactory;

    @Mock
    private RefundPolicy refundPolicy;


    @Mock
    private LockProviderFactory lockProviderFactory;

    @Mock
    private LockProvider lockProvider;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private CancellationService cancellationService;

    private final BookingVisit pastVisit = visit(10L, LocalDateTime.now().minusDays(1));
    private final BookingVisit nextWeekVisit = visit(11L, LocalDateTime.now().plusWeeks(1));
    private final BookingVisit twoWeeksVisit = visit(12L, LocalDateTime.now().plusWeeks(2));

    @BeforeEach
    void setUp() {
        lenient().when(lockProviderFactory.lockProvider()).thenReturn(lockProvider);
        lenient().when(maidRepository.findWithLockById(any())).thenReturn(Optional.of(new Maid()));
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        lenient().when(refundPolicyFactory.refundPolicy()).thenReturn(refundPolicy);
        lenient().when(refundPolicy.refundFor(any(), any(), any())).thenAnswer(refundOf(BigDecimal.valueOf(250)));
        lenient().when(refundRepository.saveAll(any())).thenAnswer(invocation -> {
            List<Refund> refunds = invocation.getArgument(0);
            long nextId = 70L;
            for (Refund refund : refunds) {
                refund.setId(nextId++);
            }
            return refunds;
        });
    }

    @Test
    void singleVisitCancelsOnlyThatVisitAndKeepsThePlanConfirmed() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit, twoWeeksVisit);

        CancelBookingResponse response = cancellationService.cancel(singleVisit(11L));

        assertThat(nextWeekVisit.getStatus()).isEqualTo(BookingVisitStatus.CANCELLED);
        assertThat(twoWeeksVisit.getStatus()).isEqualTo(BookingVisitStatus.BOOKED);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
        assertThat(response.cancelledVisitIds()).containsExactly(11L);
    }

    @Test
    void wholePlanCancelsEveryUpcomingVisitAndTerminatesThePlan() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit, twoWeeksVisit);

        CancelBookingResponse response = cancellationService.cancel(wholePlan());

        assertThat(response.cancelledVisitIds()).containsExactly(11L, 12L);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.TERMINATED);
        assertThat(response.bookingPlanStatus()).isEqualTo(BookingPlanStatus.TERMINATED);
    }

    @Test
    void wholePlanLeavesVisitsThatAlreadyHappened() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, pastVisit, nextWeekVisit);

        CancelBookingResponse response = cancellationService.cancel(wholePlan());

        assertThat(response.cancelledVisitIds()).containsExactly(11L);
        assertThat(pastVisit.getStatus()).isEqualTo(BookingVisitStatus.BOOKED);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.TERMINATED);
    }

    @Test
    void cancellingTheLastUpcomingVisitOfARecurringPlanKeepsThePlanConfirmed() {
        twoWeeksVisit.setStatus(BookingVisitStatus.CANCELLED);
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit, twoWeeksVisit);

        cancellationService.cancel(singleVisit(11L));

        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
    }

    @Test
    void singleVisitOfAScheduledPlanTerminatesThePlan() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit);
        bookingPlan.setBookingType(BookingType.SCHEDULED);

        CancelBookingResponse response = cancellationService.cancel(singleVisit(11L));

        assertThat(response.cancelledVisitIds()).containsExactly(11L);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.TERMINATED);
    }

    @Test
    void singleVisitOfAnInstantPlanTerminatesThePlan() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit);
        bookingPlan.setBookingType(BookingType.INSTANT);

        cancellationService.cancel(singleVisit(11L));

        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.TERMINATED);
    }

    @Test
    void savesOnePendingRefundPerCancelledVisitAndReturnsTheTotal() {
        givenPlan(BookingPlanStatus.CONFIRMED, pastVisit, nextWeekVisit, twoWeeksVisit);

        CancelBookingResponse response = cancellationService.cancel(wholePlan());

        assertThat(savedRefunds()).extracting(Refund::getBookingVisitId).containsExactly(11L, 12L);
        assertThat(savedRefunds()).extracting(Refund::getBookingPlanId).containsOnly(PLAN_ID);
        assertThat(savedRefunds()).extracting(Refund::getStatus).containsOnly(RefundStatus.PENDING);
        assertThat(response.refundAmount()).isEqualByComparingTo("500");
        assertThat(response.bookingPlanId()).isEqualTo(PLAN_ID);
    }

    @Test
    void skipsVisitsWithNothingToRefund() {
        givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit, twoWeeksVisit);
        doAnswer(refundOf(BigDecimal.ZERO)).when(refundPolicy).refundFor(any(), eq(nextWeekVisit), any());

        CancelBookingResponse response = cancellationService.cancel(wholePlan());

        assertThat(savedRefunds()).extracting(Refund::getBookingVisitId).containsExactly(12L);
        assertThat(response.refundAmount()).isEqualByComparingTo("250");
    }

    @Test
    void nothingToRefundSavesNoRefund() {
        givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit);
        doAnswer(refundOf(BigDecimal.ZERO)).when(refundPolicy).refundFor(any(), any(), any());

        CancelBookingResponse response = cancellationService.cancel(wholePlan());

        assertThat(response.refundAmount()).isEqualByComparingTo("0");
        verify(refundRepository, never()).saveAll(any());
    }

    @Test
    void locksTheMaidAroundTheCancellation() {
        givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit);

        cancellationService.cancel(wholePlan());

        InOrder order = inOrder(lockProvider, maidRepository, refundRepository);
        order.verify(lockProvider).lock(LOCK_KEY);
        order.verify(maidRepository).findWithLockById(1L);
        order.verify(refundRepository).saveAll(any());
        order.verify(lockProvider).unlock(LOCK_KEY);
    }

    @Test
    void rejectsPlanThatIsNotConfirmed() {
        givenPlan(BookingPlanStatus.RESERVED, nextWeekVisit);

        assertThatThrownBy(() -> cancellationService.cancel(wholePlan()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("booking plan 3 is RESERVED, only CONFIRMED plans can be cancelled");
        verify(lockProvider).unlock(LOCK_KEY);
        assertThat(nextWeekVisit.getStatus()).isEqualTo(BookingVisitStatus.BOOKED);
    }

    @Test
    void rejectsUnknownVisitWithoutLocking() {
        when(bookingPlanRepository.findByVisitsId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cancellationService.cancel(singleVisit(99L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("booking visit 99 not found");
        verifyNoInteractions(lockProvider);
    }

    @Test
    void cancellingAnAlreadyCancelledVisitCancelsNothing() {
        nextWeekVisit.setStatus(BookingVisitStatus.CANCELLED);
        givenPlan(BookingPlanStatus.CONFIRMED, nextWeekVisit, twoWeeksVisit);

        CancelBookingResponse response = cancellationService.cancel(singleVisit(11L));

        assertThat(response.cancelledVisitIds()).isEmpty();
        assertThat(response.refundAmount()).isEqualByComparingTo("0");
        verifyNoInteractions(refundRepository);
    }

    @Test
    void cancellingAVisitThatHasStartedCancelsNothing() {
        givenPlan(BookingPlanStatus.CONFIRMED, pastVisit, nextWeekVisit);

        CancelBookingResponse response = cancellationService.cancel(singleVisit(10L));

        assertThat(response.cancelledVisitIds()).isEmpty();
        assertThat(pastVisit.getStatus()).isEqualTo(BookingVisitStatus.BOOKED);
        verifyNoInteractions(refundRepository);
    }

    @Test
    void wholePlanWithNoUpcomingVisitsCancelsNothing() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, pastVisit);

        CancelBookingResponse response = cancellationService.cancel(wholePlan());

        assertThat(response.cancelledVisitIds()).isEmpty();
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
    }

    @Test
    void terminatedPlanCannotBeCancelledAgain() {
        nextWeekVisit.setStatus(BookingVisitStatus.CANCELLED);
        givenPlan(BookingPlanStatus.TERMINATED, nextWeekVisit, twoWeeksVisit);

        assertThatThrownBy(() -> cancellationService.cancel(singleVisit(12L)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("booking plan 3 is TERMINATED, only CONFIRMED plans can be cancelled");
        assertThat(twoWeeksVisit.getStatus()).isEqualTo(BookingVisitStatus.BOOKED);
    }

    @Test
    void singleVisitCancelLeavesOtherFutureVisitsBooked() {
        BookingPlan bookingPlan = givenPlan(BookingPlanStatus.CONFIRMED, pastVisit, nextWeekVisit, twoWeeksVisit);

        CancelBookingResponse response = cancellationService.cancel(singleVisit(12L));

        assertThat(response.cancelledVisitIds()).containsExactly(12L);
        assertThat(nextWeekVisit.getStatus()).isEqualTo(BookingVisitStatus.BOOKED);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
        assertThat(savedRefunds()).extracting(Refund::getBookingVisitId).containsExactly(12L);
    }

    @Test
    void failsWhenPlanDoesNotExistWithoutLocking() {
        when(bookingPlanRepository.findById(PLAN_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cancellationService.cancel(wholePlan()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("booking plan 3 not found");
        verifyNoInteractions(lockProvider);
    }

    private static Answer<Refund> refundOf(BigDecimal amount) {
        return invocation -> new Refund(invocation.getArgument(0), invocation.getArgument(1), amount);
    }

    @SuppressWarnings("unchecked")
    private List<Refund> savedRefunds() {
        ArgumentCaptor<List<Refund>> savedRefunds = ArgumentCaptor.forClass(List.class);
        verify(refundRepository).saveAll(savedRefunds.capture());
        return savedRefunds.getValue();
    }

    private BookingPlan givenPlan(BookingPlanStatus status, BookingVisit... visits) {
        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setId(PLAN_ID);
        bookingPlan.setMaidId(1L);
        bookingPlan.setBookingType(BookingType.RECURRING);
        bookingPlan.setStatus(status);
        bookingPlan.setVisits(List.of(visits));
        lenient().when(bookingPlanRepository.findById(PLAN_ID)).thenReturn(Optional.of(bookingPlan));
        for (BookingVisit visit : visits) {
            lenient().when(bookingPlanRepository.findByVisitsId(visit.getId())).thenReturn(Optional.of(bookingPlan));
        }
        return bookingPlan;
    }

    private static BookingVisit visit(Long id, LocalDateTime startTime) {
        BookingVisit visit = new BookingVisit(startTime, 60, BigDecimal.valueOf(250));
        visit.setId(id);
        return visit;
    }

    private static CancelBookingRequest singleVisit(Long bookingVisitId) {
        return new CancelBookingRequest(CancellationScope.SINGLE_VISIT, bookingVisitId);
    }

    private static CancelBookingRequest wholePlan() {
        return new CancelBookingRequest(CancellationScope.WHOLE_PLAN, PLAN_ID);
    }
}
