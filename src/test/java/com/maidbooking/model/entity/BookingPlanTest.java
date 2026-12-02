package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookingPlanTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final LocalDate MONDAY = MONDAY_10_AM.toLocalDate();

    @Test
    void copiesRequestDetailsAndWaitsForPayment() {
        BookMaidRequest request = new BookMaidRequest("customer-1", 7L, ServiceType.COOKING, BookingType.SCHEDULED, MONDAY_10_AM, 60, null, null);
        BookingVisit visit = new BookingVisit(MONDAY_10_AM, 60, BigDecimal.valueOf(200));

        BookingPlan bookingPlan = new BookingPlan(request, "0 0 10 4 1 *", MONDAY, MONDAY, List.of(visit));

        assertThat(bookingPlan.getCustomerId()).isEqualTo("customer-1");
        assertThat(bookingPlan.getMaidId()).isEqualTo(7L);
        assertThat(bookingPlan.getServiceType()).isEqualTo(ServiceType.COOKING);
        assertThat(bookingPlan.getBookingType()).isEqualTo(BookingType.SCHEDULED);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(bookingPlan.getCronExpression()).isEqualTo("0 0 10 4 1 *");
        assertThat(bookingPlan.getStartDate()).isEqualTo(MONDAY);
        assertThat(bookingPlan.getEndDate()).isEqualTo(MONDAY);
        assertThat(bookingPlan.getVisits()).containsExactly(visit);
        assertThat(bookingPlan.getCreatedAt()).isNotNull();
    }
}
