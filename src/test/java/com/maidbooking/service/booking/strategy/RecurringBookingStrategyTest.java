package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.MaidAvailabilityHelper;
import com.maidbooking.service.pricing.PricingStrategyFactory;
import com.maidbooking.service.pricing.PricingType;
import com.maidbooking.service.pricing.StandardPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RecurringBookingStrategyTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final LocalDate FRIDAY = LocalDate.of(2027, 1, 8);
    private static final LocalDate NEXT_FRIDAY = FRIDAY.plusWeeks(1);
    private static final String WEEKDAYS_AT_10_AM = "0 0 10 * * MON-FRI";

    @Mock
    private MaidAvailabilityHelper calendarChecker;

    private final PricingStrategyFactory pricingStrategyFactory = standardPricingFactory();

    private RecurringBookingStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new RecurringBookingStrategy(calendarChecker, pricingStrategyFactory);
        ReflectionTestUtils.setField(strategy, "holdTtl", Duration.ofMinutes(15));
        ReflectionTestUtils.setField(strategy, "maxVisits", 100);
    }

    @Test
    void typeIsRecurring() {
        assertThat(strategy.getBookingType()).isEqualTo(BookingType.RECURRING);
    }

    @Test
    void createsOneVisitForEveryCronTimeUpToEndDate() {
        BookingPlan bookingPlan = strategy.prepareBookingPlan(request(WEEKDAYS_AT_10_AM, 60, FRIDAY), maid());

        assertThat(bookingPlan.getVisits())
                .extracting(BookingVisit::getStartTime)
                .containsExactly(MONDAY_10_AM, MONDAY_10_AM.plusDays(1), MONDAY_10_AM.plusDays(2), MONDAY_10_AM.plusDays(3), MONDAY_10_AM.plusDays(4));
    }

    @Test
    void includesVisitsOnTheEndDate() {
        BookingPlan bookingPlan = strategy.prepareBookingPlan(request("0 0 10 * * FRI", 60, FRIDAY), maid());

        assertThat(bookingPlan.getVisits())
                .extracting(BookingVisit::getStartTime)
                .containsExactly(FRIDAY.atTime(10, 0));
    }

    @Test
    void planKeepsRequestedCronAndDates() {
        BookingPlan bookingPlan = strategy.prepareBookingPlan(request(WEEKDAYS_AT_10_AM, 60, NEXT_FRIDAY), maid());

        assertThat(bookingPlan.getCronExpression()).isEqualTo(WEEKDAYS_AT_10_AM);
        assertThat(bookingPlan.getStartDate()).isEqualTo(MONDAY_10_AM.toLocalDate());
        assertThat(bookingPlan.getEndDate()).isEqualTo(NEXT_FRIDAY);
    }

    @Test
    void stopsAtMaxVisitsAndKeepsRequestedEndDate() {
        ReflectionTestUtils.setField(strategy, "maxVisits", 3);

        BookingPlan bookingPlan = strategy.prepareBookingPlan(request(WEEKDAYS_AT_10_AM, 60, NEXT_FRIDAY), maid());

        assertThat(bookingPlan.getVisits()).hasSize(3);
        assertThat(bookingPlan.getEndDate()).isEqualTo(NEXT_FRIDAY);
    }

    @Test
    void checksMaidCalendarForEveryVisit() {
        Maid maid = maid();

        strategy.prepareBookingPlan(request(WEEKDAYS_AT_10_AM, 60, FRIDAY), maid);

        verify(calendarChecker, times(5)).ensureAvailable(eq(maid), any(), any());
    }

    @Test
    void failsWhenCronHasNoTimeInRange() {
        assertThatThrownBy(() -> strategy.prepareBookingPlan(request("0 0 10 * * SUN", 60, FRIDAY), maid()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("cronExpression has no occurrence between startTime and endDate");
    }

    @Test
    void failsWhenVisitsOverlapEachOtherWithoutCheckingMaidCalendar() {
        assertThatThrownBy(() -> strategy.prepareBookingPlan(request("0 0 * * * *", 90, MONDAY_10_AM.toLocalDate()), maid()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("recurring visits overlap each other, reduce the duration or the frequency");
        verifyNoInteractions(calendarChecker);
    }

    @Test
    void failsWhenAnyVisitIsNotFree() {
        LocalDateTime wednesday10Am = MONDAY_10_AM.plusDays(2);
        lenient().doThrow(new ConflictException("maid 1 is already booked")).when(calendarChecker).ensureAvailable(any(), eq(wednesday10Am), any());

        assertThatThrownBy(() -> strategy.prepareBookingPlan(request(WEEKDAYS_AT_10_AM, 60, FRIDAY), maid()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("maid 1 is already booked");
    }


    @Test
    void rejectsStartSoonerThanTheHoldTime() {
        LocalDateTime soon = LocalDateTime.now().plusMinutes(10);

        assertThatThrownBy(() -> strategy.prepareBookingPlan(new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.RECURRING, soon, 60, "0 0 10 * * *", soon.toLocalDate().plusDays(5)), maid()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("startTime must be at least 15 minutes from now, use INSTANT to book sooner");
        verifyNoInteractions(calendarChecker);
    }

    private BookMaidRequest request(String cronExpression, int durationInMinutes, LocalDate endDate) {
        return new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.RECURRING, MONDAY_10_AM, durationInMinutes, cronExpression, endDate);
    }

    private Maid maid() {
        Maid maid = new Maid();
        maid.setId(1L);
        maid.setPricePerHour(BigDecimal.valueOf(250));
        return maid;
    }

    private static PricingStrategyFactory standardPricingFactory() {
        PricingStrategyFactory factory = new PricingStrategyFactory(List.of(new StandardPricingStrategy()));
        ReflectionTestUtils.setField(factory, "pricingType", PricingType.STANDARD);
        return factory;
    }
}
