package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import org.springframework.beans.factory.annotation.Value;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

public abstract class BookingStrategy {

    @Value("${booking.hold.ttl}")
    private Duration holdTtl;

    public abstract BookingType type();

    public abstract BookingPlan prepareBookingPlan(BookMaidRequest request, Maid maid);

    protected BookingPlan newBookingPlan(BookMaidRequest request, String cronExpression, LocalDate startDate, LocalDate endDate, List<BookingVisit> visits) {
        return new BookingPlan(request, cronExpression, startDate, endDate, visits, holdTtl);
    }
}
