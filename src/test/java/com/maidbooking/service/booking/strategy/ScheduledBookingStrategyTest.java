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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ScheduledBookingStrategyTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);

    @Mock
    private MaidAvailabilityHelper calendarChecker;

    private final PricingStrategyFactory pricingStrategyFactory = standardPricingFactory();

    private ScheduledBookingStrategy strategy;

    private final BookMaidRequest request = new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 120, null, null);

    @BeforeEach
    void setUp() {
        strategy = new ScheduledBookingStrategy(calendarChecker, pricingStrategyFactory);
        ReflectionTestUtils.setField(strategy, "holdTtl", Duration.ofMinutes(15));
    }

    @Test
    void typeIsScheduled() {
        assertThat(strategy.getBookingType()).isEqualTo(BookingType.SCHEDULED);
    }

    @Test
    void holdsThePlanForTheConfiguredTime() {
        BookingPlan bookingPlan = strategy.prepareBookingPlan(request, maid());

        assertThat(bookingPlan.getHoldExpiresAt()).isEqualTo(bookingPlan.getCreatedAt().plusMinutes(15));
    }

    @Test
    void createsOneVisitAtTheRequestedTime() {
        BookingPlan bookingPlan = strategy.prepareBookingPlan(request, maid());

        assertThat(bookingPlan.getVisits()).hasSize(1);
        BookingVisit visit = bookingPlan.getVisits().get(0);
        assertThat(visit.getStartTime()).isEqualTo(MONDAY_10_AM);
        assertThat(visit.getEndTime()).isEqualTo(MONDAY_10_AM.plusHours(2));
        assertThat(visit.getAmount()).isEqualByComparingTo("500.00");
    }

    @Test
    void planRunsOnTheVisitDayWithOneTimeCron() {
        BookingPlan bookingPlan = strategy.prepareBookingPlan(request, maid());

        assertThat(bookingPlan.getStartDate()).isEqualTo(MONDAY_10_AM.toLocalDate());
        assertThat(bookingPlan.getEndDate()).isEqualTo(MONDAY_10_AM.toLocalDate());
        assertThat(bookingPlan.getCronExpression()).isEqualTo("0 0 10 4 1 *");
    }

    @Test
    void checksMaidCalendarForTheVisit() {
        Maid maid = maid();

        strategy.prepareBookingPlan(request, maid);

        verify(calendarChecker).ensureAvailable(maid, MONDAY_10_AM, MONDAY_10_AM.plusHours(2));
    }

    @Test
    void failsWhenMaidIsNotFree() {
        doThrow(new ConflictException("maid 1 is already booked")).when(calendarChecker).ensureAvailable(any(), any(), any());

        assertThatThrownBy(() -> strategy.prepareBookingPlan(request, maid()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("maid 1 is already booked");
    }


    @Test
    void rejectsStartSoonerThanTheHoldTime() {
        LocalDateTime soon = LocalDateTime.now().plusMinutes(10);

        assertThatThrownBy(() -> strategy.prepareBookingPlan(new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.SCHEDULED, soon, 60, null, null), maid()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("startTime must be at least 15 minutes from now, use INSTANT to book sooner");
        verifyNoInteractions(calendarChecker);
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
