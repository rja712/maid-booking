package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.MaidCalendarChecker;
import com.maidbooking.service.pricing.PricingStrategyFactory;
import com.maidbooking.service.pricing.PricingType;
import com.maidbooking.service.pricing.StandardPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class InstantBookingStrategyTest {

    @Mock
    private MaidCalendarChecker calendarChecker;

    private final PricingStrategyFactory pricingStrategyFactory = new PricingStrategyFactory(List.of(new StandardPricingStrategy()), PricingType.STANDARD);

    private InstantBookingStrategy strategy;

    private final BookMaidRequest request = new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.INSTANT, null, 60, null, null);

    @BeforeEach
    void setUp() {
        strategy = new InstantBookingStrategy(calendarChecker, pricingStrategyFactory);
    }

    @Test
    void typeIsInstant() {
        assertThat(strategy.type()).isEqualTo(BookingType.INSTANT);
    }

    @Test
    void createsOneVisitStartingNowRoundedToTheMinute() {
        LocalDateTime before = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);

        BookingPlan bookingPlan = strategy.prepareBookingPlan(request, maid());

        LocalDateTime after = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        assertThat(bookingPlan.getVisits()).hasSize(1);
        BookingVisit visit = bookingPlan.getVisits().get(0);
        assertThat(visit.getStartTime()).isBetween(before, after);
        assertThat(visit.getEndTime()).isEqualTo(visit.getStartTime().plusMinutes(60));
        assertThat(visit.getAmount()).isEqualByComparingTo("250.00");
        assertThat(bookingPlan.getStartDate()).isEqualTo(visit.getStartTime().toLocalDate());
        assertThat(bookingPlan.getEndDate()).isEqualTo(visit.getStartTime().toLocalDate());
    }

    @Test
    void checksMaidCalendarForTheVisit() {
        Maid maid = maid();

        BookingPlan bookingPlan = strategy.prepareBookingPlan(request, maid);

        BookingVisit visit = bookingPlan.getVisits().get(0);
        verify(calendarChecker).ensureSlotIsFree(maid, visit.getStartTime(), visit.getEndTime());
    }

    @Test
    void failsWhenMaidIsNotFree() {
        doThrow(new ConflictException("maid 1 is already booked")).when(calendarChecker).ensureSlotIsFree(any(), any(), any());

        assertThatThrownBy(() -> strategy.prepareBookingPlan(request, maid()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("maid 1 is already booked");
    }

    private Maid maid() {
        Maid maid = new Maid();
        maid.setId(1L);
        maid.setPricePerHour(BigDecimal.valueOf(250));
        return maid;
    }
}
