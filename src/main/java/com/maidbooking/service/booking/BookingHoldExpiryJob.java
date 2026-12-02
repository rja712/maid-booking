package com.maidbooking.service.booking;

import com.maidbooking.repository.BookingPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class BookingHoldExpiryJob {

    private final BookingPlanRepository bookingPlanRepository;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${booking.hold.cleanup-interval}")
    public void expireOverdueHolds() {
        transactionTemplate.executeWithoutResult(status -> {
            bookingPlanRepository.markBookingPlanExpired(LocalDateTime.now());
            bookingPlanRepository.markBookingVisitExpired();
        });
    }
}
