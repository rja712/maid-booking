package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.service.booking.MaidAvailabilityHelper;
import com.maidbooking.service.pricing.PricingStrategyFactory;
import com.maidbooking.service.pricing.PricingType;
import com.maidbooking.service.pricing.StandardPricingStrategy;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class BookingStrategyFactoryTest {

    private final MaidAvailabilityHelper calendarChecker = mock(MaidAvailabilityHelper.class);
    private final PricingStrategyFactory pricingStrategyFactory = standardPricingFactory();
    private final InstantBookingStrategy instantStrategy = new InstantBookingStrategy(calendarChecker, pricingStrategyFactory);
    private final ScheduledBookingStrategy scheduledStrategy = new ScheduledBookingStrategy(calendarChecker, pricingStrategyFactory);
    private final RecurringBookingStrategy recurringStrategy = new RecurringBookingStrategy(calendarChecker, pricingStrategyFactory);

    @Test
    void givesTheStrategyForEachBookingType() {
        BookingStrategyFactory factory = new BookingStrategyFactory(List.of(instantStrategy, scheduledStrategy, recurringStrategy));

        assertThat(factory.getStrategy(BookingType.INSTANT)).isSameAs(instantStrategy);
        assertThat(factory.getStrategy(BookingType.SCHEDULED)).isSameAs(scheduledStrategy);
        assertThat(factory.getStrategy(BookingType.RECURRING)).isSameAs(recurringStrategy);
    }

    @Test
    void rejectsBookingTypeWithoutStrategy() {
        BookingStrategyFactory factory = new BookingStrategyFactory(List.of(instantStrategy));

        assertThatThrownBy(() -> factory.getStrategy(BookingType.RECURRING))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("booking type RECURRING is not supported");
    }

    private static PricingStrategyFactory standardPricingFactory() {
        PricingStrategyFactory factory = new PricingStrategyFactory(List.of(new StandardPricingStrategy()));
        ReflectionTestUtils.setField(factory, "pricingType", PricingType.STANDARD);
        return factory;
    }
}
