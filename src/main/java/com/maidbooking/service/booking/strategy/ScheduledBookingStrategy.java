package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.entity.Booking;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.MaidCalendarChecker;
import com.maidbooking.util.CronUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ScheduledBookingStrategy implements BookingStrategy {

    private final MaidCalendarChecker calendarChecker;

    @Override
    public BookingType type() {
        return BookingType.SCHEDULED;
    }

    @Override
    public Plan createPlan(BookMaidRequest request, Maid maid) {

        LocalDateTime startTime = request.startTime();
        Booking booking = new Booking(startTime, request.durationInMinutes(), maid.getPricePerHour());
        calendarChecker.ensureSlotIsFree(maid, booking.getStartTime(), booking.getEndTime());
        LocalDate date = startTime.toLocalDate();
        return new Plan(request, CronUtil.oneTime(startTime), date, date, List.of(booking));
    }
}
