package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import org.springframework.beans.factory.annotation.Value;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public abstract class BookingStrategy {

    @Value("${booking.hold.ttl}")
    private Duration holdTtl;

    public abstract BookingType getBookingType();

    public abstract BookingPlan prepareBookingPlan(BookMaidRequest request, Maid maid);

    protected void validateLeadTime(LocalDateTime startTime) {

        LocalDateTime earliestStart = LocalDateTime.now().plus(holdTtl);

        if (startTime.isBefore(earliestStart)) {
            throw new InvalidRequestException("startTime must be at least " + holdTtl.toMinutes() + " minutes from now, use INSTANT to book sooner");
        }
    }

    protected BookingPlan newBookingPlan(BookMaidRequest request, String cronExpression, LocalDate startDate, LocalDate endDate, List<BookingVisit> visits) {
        return new BookingPlan(request, cronExpression, startDate, endDate, visits, holdTtl);
    }
}
