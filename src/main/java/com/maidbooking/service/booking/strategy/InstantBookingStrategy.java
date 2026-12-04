package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.MaidAvailabilityHelper;
import com.maidbooking.service.pricing.PricingStrategyFactory;
import com.maidbooking.util.CronUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
public class InstantBookingStrategy extends BookingStrategy {

    private final MaidAvailabilityHelper maidAvailabilityHelper;
    private final PricingStrategyFactory pricingStrategyFactory;

    @Override
    public BookingType getBookingType() {
        return BookingType.INSTANT;
    }

    @Override
    public BookingPlan prepareBookingPlan(BookMaidRequest request, Maid maid) {

        LocalDateTime startTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);

        BigDecimal amount = pricingStrategyFactory
                .pricingStrategy()
                .priceOf(maid, startTime, request.durationInMinutes());

        BookingVisit visit = new BookingVisit(startTime, request.durationInMinutes(), amount);

        maidAvailabilityHelper.ensureAvailable(maid, visit.getStartTime(), visit.getEndTime());

        LocalDate date = startTime.toLocalDate();
        return newBookingPlan(request, CronUtil.oneTime(startTime), date, date, List.of(visit));
    }
}
