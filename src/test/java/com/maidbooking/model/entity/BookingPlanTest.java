package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookingPlanTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final LocalDate MONDAY = MONDAY_10_AM.toLocalDate();

    private final BookMaidRequest request = new BookMaidRequest("customer-1", 7L, ServiceType.COOKING, BookingType.RECURRING, MONDAY_10_AM, 60, "0 0 10 * * *", MONDAY.plusDays(1));

    @Test
    void copiesRequestDetailsAndWaitsForPayment() {
        BookingVisit visit = new BookingVisit(MONDAY_10_AM, 60, BigDecimal.valueOf(200));

        BookingPlan bookingPlan = new BookingPlan(request, "0 0 10 * * *", MONDAY, MONDAY.plusDays(1), List.of(visit), Duration.ofMinutes(15));

        assertThat(bookingPlan.getCustomerId()).isEqualTo("customer-1");
        assertThat(bookingPlan.getMaidId()).isEqualTo(7L);
        assertThat(bookingPlan.getServiceType()).isEqualTo(ServiceType.COOKING);
        assertThat(bookingPlan.getBookingType()).isEqualTo(BookingType.RECURRING);
        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.PENDING);
        assertThat(bookingPlan.getCronExpression()).isEqualTo("0 0 10 * * *");
        assertThat(bookingPlan.getStartDate()).isEqualTo(MONDAY);
        assertThat(bookingPlan.getEndDate()).isEqualTo(MONDAY.plusDays(1));
        assertThat(bookingPlan.getVisits()).containsExactly(visit);
        assertThat(bookingPlan.getCreatedAt()).isNotNull();
    }

    @Test
    void holdExpiryIsSetFromCreationTime() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 240);

        assertThat(bookingPlan.getHoldExpiresAt()).isEqualTo(bookingPlan.getCreatedAt().plusMinutes(15));
    }

    @Test
    void holdIsLiveBeforeExpiry() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 240);

        assertThat(bookingPlan.isHoldExpired(bookingPlan.getHoldExpiresAt().minusSeconds(1))).isFalse();
    }

    @Test
    void holdIsExpiredAtAndAfterExpiry() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 240);

        assertThat(bookingPlan.isHoldExpired(bookingPlan.getHoldExpiresAt())).isTrue();
        assertThat(bookingPlan.isHoldExpired(bookingPlan.getHoldExpiresAt().plusSeconds(1))).isTrue();
    }

    @Test
    void totalAmountIsTheSumOfAllVisits() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 240);

        assertThat(bookingPlan.getTotalAmount()).isEqualByComparingTo("440");
    }

    @Test
    void markPaidConfirmsThePlanAndEveryVisit() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 240);

        bookingPlan.markPaid(12L);

        assertThat(bookingPlan.getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
        assertThat(bookingPlan.getVisits()).extracting(BookingVisit::getStatus).containsOnly(BookingVisitStatus.CONFIRMED);
        assertThat(bookingPlan.getVisits()).extracting(BookingVisit::getPaymentId).containsOnly(12L);
    }

    @Test
    void markPaidKeepsEachVisitAmountForLaterRefunds() {
        BookingPlan bookingPlan = planWithVisitsCosting(200, 240);

        bookingPlan.markPaid(12L);

        assertThat(bookingPlan.getVisits()).extracting(BookingVisit::getAmount).containsExactly(BigDecimal.valueOf(200), BigDecimal.valueOf(240));
    }

    private BookingPlan planWithVisitsCosting(int firstAmount, int secondAmount) {
        BookingVisit mondayVisit = new BookingVisit(MONDAY_10_AM, 60, BigDecimal.valueOf(firstAmount));
        BookingVisit tuesdayVisit = new BookingVisit(MONDAY_10_AM.plusDays(1), 60, BigDecimal.valueOf(secondAmount));
        return new BookingPlan(request, "0 0 10 * * *", MONDAY, MONDAY.plusDays(1), List.of(mondayVisit, tuesdayVisit), Duration.ofMinutes(15));
    }
}
