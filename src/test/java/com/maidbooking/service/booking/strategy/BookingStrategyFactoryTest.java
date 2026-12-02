package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.service.booking.MaidCalendarChecker;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class BookingStrategyFactoryTest {

    private final MaidCalendarChecker calendarChecker = mock(MaidCalendarChecker.class);
    private final InstantBookingStrategy instantStrategy = new InstantBookingStrategy(calendarChecker);
    private final ScheduledBookingStrategy scheduledStrategy = new ScheduledBookingStrategy(calendarChecker);
    private final RecurringBookingStrategy recurringStrategy = new RecurringBookingStrategy(calendarChecker);

    @Test
    void givesTheStrategyForEachBookingType() {
        BookingStrategyFactory factory = new BookingStrategyFactory(List.of(instantStrategy, scheduledStrategy, recurringStrategy));

        assertThat(factory.strategyFor(BookingType.INSTANT)).isSameAs(instantStrategy);
        assertThat(factory.strategyFor(BookingType.SCHEDULED)).isSameAs(scheduledStrategy);
        assertThat(factory.strategyFor(BookingType.RECURRING)).isSameAs(recurringStrategy);
    }

    @Test
    void rejectsBookingTypeWithoutStrategy() {
        BookingStrategyFactory factory = new BookingStrategyFactory(List.of(instantStrategy));

        assertThatThrownBy(() -> factory.strategyFor(BookingType.RECURRING))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("booking type RECURRING is not supported");
    }
}
