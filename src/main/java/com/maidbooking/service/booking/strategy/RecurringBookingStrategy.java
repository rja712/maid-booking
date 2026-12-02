package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.entity.Booking;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.MaidCalendarChecker;
import com.maidbooking.util.CronUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Component
@RequiredArgsConstructor
public class RecurringBookingStrategy implements BookingStrategy {

    private final MaidCalendarChecker calendarChecker;

    @Value("${booking.recurring.max-bookings}")
    private int maxBookings;

    @Override
    public BookingType type() {
        return BookingType.RECURRING;
    }

    @Override
    public Plan createPlan(BookMaidRequest request, Maid maid) {

        LocalDateTime endDateExclusive = request.endDate().plusDays(1).atStartOfDay();
        List<LocalDateTime> startTimes = CronUtil.occurrences(request.cronExpression(), request.startTime(), endDateExclusive, maxBookings);

        if (startTimes.isEmpty()) {
            throw new InvalidRequestException("cronExpression has no occurrence between startTime and endDate");
        }

        List<Booking> bookings = startTimes.stream()
                .map(startTime -> {
                    Booking booking = new Booking(startTime, request.durationInMinutes(), maid.getPricePerHour());
                    calendarChecker.ensureSlotIsFree(maid, booking.getStartTime(), booking.getEndTime());
                    return booking;
                })
                .sorted(Comparator.comparing(Booking::getStartTime))
                .toList();

        boolean overlapFound = IntStream.range(1, bookings.size())
                .anyMatch(index -> bookings.get(index).getStartTime().isBefore(bookings.get(index - 1).getEndTime()));

        if (overlapFound) {
            throw new InvalidRequestException("recurring bookings overlap each other, reduce the duration or the frequency");
        }

        return new Plan(request, request.cronExpression(), request.startTime().toLocalDate(), request.endDate(), bookings);
    }
}
