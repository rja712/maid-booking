package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.util.CronUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class RecurringBookingStrategy implements BookingStrategy {

    @Value("${booking.recurring.max-bookings}")
    private int maxBookings;

    @Override
    public BookingType type() {
        return BookingType.RECURRING;
    }

    @Override
    public PlanDraft draft(BookMaidRequest request) {

        LocalDateTime endDateExclusive = request.endDate().plusDays(1).atStartOfDay();
        List<LocalDateTime> startTimes = CronUtil.occurrences(request.cronExpression(), request.startTime(), endDateExclusive, maxBookings);

        if (startTimes.isEmpty()) {
            throw new InvalidRequestException("cronExpression has no occurrence between startTime and endDate");
        }

        return new PlanDraft(request.cronExpression(), request.startTime().toLocalDate(), request.endDate(), startTimes);
    }
}
