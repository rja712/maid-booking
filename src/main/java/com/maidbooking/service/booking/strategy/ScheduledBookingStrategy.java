package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.util.CronUtil;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class ScheduledBookingStrategy implements BookingStrategy {

    @Override
    public BookingType type() {
        return BookingType.SCHEDULED;
    }

    @Override
    public PlanDraft draft(BookMaidRequest request) {
        LocalDateTime startTime = request.startTime();
        String cronExpression = CronUtil.oneTime(startTime);
        return new PlanDraft(cronExpression, startTime.toLocalDate(), startTime.toLocalDate(), List.of(startTime));
    }
}
