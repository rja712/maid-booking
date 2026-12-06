package com.maidbooking.service.refund;

import com.maidbooking.event.factory.EventPublisher;
import com.maidbooking.event.factory.EventPublisherFactory;
import com.maidbooking.exception.LockBusyException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.event.RefundRequestedEvent;
import com.maidbooking.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefundRelayJob {

    private static final String RELAY_LOCK_KEY = "refund-relay";

    private final RefundRepository refundRepository;
    private final EventPublisherFactory eventPublisherFactory;
    private final LockProviderFactory lockProviderFactory;
    private final TransactionTemplate transactionTemplate;

    @Value("${booking.event.requeue-after}")
    private Duration requeueAfter;

    @Scheduled(fixedDelayString = "${booking.event.relay-interval}", initialDelayString = "${booking.event.relay-interval}")
    public void relayPendingRefunds() {

        LockProvider lockProvider = lockProviderFactory.lockProvider();
        EventPublisher eventPublisher = eventPublisherFactory.eventPublisher();

        try {
            lockProvider.lock(RELAY_LOCK_KEY);
        } catch (LockBusyException exception) {
            log.debug("Refund relay running elsewhere. key={}", RELAY_LOCK_KEY);
            return;
        }

        try {
            relay(eventPublisher);
        } finally {
            lockProvider.unlock(RELAY_LOCK_KEY);
        }
    }

    private void relay(EventPublisher eventPublisher) {

        LocalDateTime queuedBefore = LocalDateTime.now().minus(requeueAfter);
        List<Refund> refundList = refundRepository.findReadyToQueue(RefundStatus.PENDING, queuedBefore);

        for (Refund refund : refundList) {
            try {
                eventPublisher.publish(new RefundRequestedEvent(refund.getId()));
                transactionTemplate.executeWithoutResult(status -> refundRepository.markQueued(refund.getId(), LocalDateTime.now()));
            } catch (RuntimeException exception) {
                log.warn("Refund relay failed. refundId={}", refund.getId(), exception);
            }
        }
    }
}
