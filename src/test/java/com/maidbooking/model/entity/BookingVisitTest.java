package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class BookingVisitTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);

    @Test
    void endTimeIsStartTimePlusDuration() {
        BookingVisit visit = new BookingVisit(MONDAY_10_AM, 90, BigDecimal.valueOf(200));

        assertThat(visit.getStartTime()).isEqualTo(MONDAY_10_AM);
        assertThat(visit.getEndTime()).isEqualTo(MONDAY_10_AM.plusMinutes(90));
    }

    @Test
    void amountIsPricePerHourTimesHours() {
        BookingVisit visit = new BookingVisit(MONDAY_10_AM, 90, BigDecimal.valueOf(200));

        assertThat(visit.getAmount()).isEqualByComparingTo("300.00");
    }

    @Test
    void amountIsRoundedToTwoDecimals() {
        BookingVisit visit = new BookingVisit(MONDAY_10_AM, 20, BigDecimal.valueOf(100));

        assertThat(visit.getAmount()).isEqualByComparingTo("33.33");
    }

    @Test
    void newVisitWaitsForPayment() {
        BookingVisit visit = new BookingVisit(MONDAY_10_AM, 60, BigDecimal.valueOf(200));

        assertThat(visit.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }
}
