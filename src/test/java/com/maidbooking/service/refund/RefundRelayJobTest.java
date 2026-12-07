package com.maidbooking.service.refund;

import com.maidbooking.event.factory.EventPublisher;
import com.maidbooking.event.factory.EventPublisherFactory;
import com.maidbooking.exception.LockBusyException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.event.RefundRequestedEvent;
import com.maidbooking.repository.RefundRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundRelayJobTest {

    private static final String RELAY_LOCK_KEY = "refund-relay";

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private EventPublisherFactory eventPublisherFactory;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private LockProviderFactory lockProviderFactory;

    @Mock
    private LockProvider lockProvider;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private RefundRelayJob refundRelayJob;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ReflectionTestUtils.setField(refundRelayJob, "requeueAfter", Duration.ofMinutes(5));
        when(lockProviderFactory.lockProvider()).thenReturn(lockProvider);
        when(eventPublisherFactory.eventPublisher()).thenReturn(eventPublisher);
        lenient().when(refundRepository.findReadyToQueue(eq(RefundStatus.PENDING), any())).thenReturn(List.of(pendingRefund(70L), pendingRefund(71L)));
        lenient().doAnswer(invocation -> {
            invocation.<Consumer<Object>>getArgument(0).accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    @Test
    void publishesEachRefundThenMarksItQueued() {
        refundRelayJob.relayPendingRefunds();

        InOrder order = inOrder(lockProvider, eventPublisher, refundRepository);
        order.verify(lockProvider).lock(RELAY_LOCK_KEY);
        order.verify(eventPublisher).publish(new RefundRequestedEvent(70L));
        order.verify(refundRepository).markQueued(eq(70L), any());
        order.verify(eventPublisher).publish(new RefundRequestedEvent(71L));
        order.verify(refundRepository).markQueued(eq(71L), any());
        order.verify(lockProvider).unlock(RELAY_LOCK_KEY);
    }

    @Test
    void aFailedPublishIsNotMarkedAndDoesNotStopTheRest() {
        doThrow(new IllegalStateException("broker down")).when(eventPublisher).publish(new RefundRequestedEvent(70L));

        refundRelayJob.relayPendingRefunds();

        verify(refundRepository, never()).markQueued(eq(70L), any());
        verify(refundRepository).markQueued(eq(71L), any());
    }

    @Test
    void skipsTheRunWhenAnotherInstanceIsRelaying() {
        doThrow(new LockBusyException(RELAY_LOCK_KEY + " is busy, please try again")).when(lockProvider).lock(RELAY_LOCK_KEY);

        refundRelayJob.relayPendingRefunds();

        verifyNoInteractions(refundRepository, eventPublisher);
        verify(lockProvider, never()).unlock(any());
    }

    private Refund pendingRefund(Long refundId) {
        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setId(3L);
        BookingVisit bookingVisit = new BookingVisit();
        bookingVisit.setId(refundId);
        Refund pendingRefund = new Refund(bookingPlan, List.of(bookingVisit), BigDecimal.valueOf(250));
        pendingRefund.setId(refundId);
        return pendingRefund;
    }
}
