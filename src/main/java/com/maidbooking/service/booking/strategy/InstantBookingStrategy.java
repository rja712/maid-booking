package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.util.CronUtil;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class InstantBookingStrategy implements BookingStrategy {

    @Override
    public BookingType type() {
        return BookingType.INSTANT;
    }

    @Override
    public PlanDraft draft(BookMaidRequest request) {
        LocalDateTime startTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        String cronExpression = CronUtil.oneTime(startTime);
        return new PlanDraft(cronExpression, startTime.toLocalDate(), startTime.toLocalDate(), List.of(startTime));
    }
}
