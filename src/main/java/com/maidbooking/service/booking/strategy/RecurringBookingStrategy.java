package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.MaidAvailabilityHelper;
import com.maidbooking.service.pricing.PricingStrategy;
import com.maidbooking.service.pricing.PricingStrategyFactory;
import com.maidbooking.util.CronUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Component
@RequiredArgsConstructor
public class RecurringBookingStrategy extends BookingStrategy {

    private final MaidAvailabilityHelper maidAvailabilityHelper;
    private final PricingStrategyFactory pricingStrategyFactory;

    @Value("${booking.recurring.max-visits}")
    private int maxVisits;

    @Override
    public BookingType getBookingType() {
        return BookingType.RECURRING;
    }

    @Override
    public BookingPlan prepareBookingPlan(BookMaidRequest request, Maid maid) {

        validateLeadTime(request.startTime());

        LocalDateTime endDateExclusive = request.endDate().plusDays(1).atStartOfDay();
        List<LocalDateTime> startTimes = CronUtil.occurrences(request.cronExpression(), request.startTime(), endDateExclusive, maxVisits);

        if (startTimes.isEmpty()) {
            throw new InvalidRequestException("cronExpression has no occurrence between startTime and endDate");
        }

        PricingStrategy pricing = pricingStrategyFactory.pricingStrategy();

        List<BookingVisit> visits = startTimes.stream()
                .map(startTime -> {
                    BigDecimal amount = pricing.priceOf(maid, startTime, request.durationInMinutes());
                    return new BookingVisit(startTime, request.durationInMinutes(), amount);
                })
                .sorted(Comparator.comparing(BookingVisit::getStartTime))
                .toList();

        boolean visitsOverlapEachOther = IntStream.range(1, visits.size())
                .anyMatch(index -> visits.get(index).getStartTime().isBefore(visits.get(index - 1).getEndTime()));

        if (visitsOverlapEachOther) {
            throw new InvalidRequestException("recurring visits overlap each other, reduce the duration or the frequency");
        }

        for (BookingVisit visit : visits) {
            maidAvailabilityHelper.ensureAvailable(maid, visit.getStartTime(), visit.getEndTime());
        }

        return newBookingPlan(request, request.cronExpression(), request.startTime().toLocalDate(), request.endDate(), visits);
    }
}
