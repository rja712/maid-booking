package com.maidbooking.service.refund;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.service.refund.factory.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RefundPolicyTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final BookingVisit VISIT = new BookingVisit(MONDAY_10_AM, 60, new BigDecimal("250.00"));
    private static final BookingVisit NEXT_WEEK_VISIT = new BookingVisit(MONDAY_10_AM.plusWeeks(1), 60, new BigDecimal("250.00"));

    private final BookingPlan bookingPlan = new BookingPlan();
    private final FullRefundPolicy fullRefundPolicy = new FullRefundPolicy();
    private final TimeBasedRefundPolicy timeBasedRefundPolicy = new TimeBasedRefundPolicy();

    {
        ReflectionTestUtils.setField(timeBasedRefundPolicy, "fullRefundBefore", Duration.ofHours(24));
        bookingPlan.setId(3L);
        VISIT.setId(11L);
        NEXT_WEEK_VISIT.setId(12L);
    }

    @Test
    void fullPolicyRefundsTheWholeVisitEvenAnHourBefore() {
        assertThat(fullRefundPolicy.refundFor(bookingPlan, List.of(VISIT), MONDAY_10_AM.minusHours(1)).getAmount()).isEqualByComparingTo("250.00");
    }

    @Test
    void timeBasedPolicyRefundsInFullWhenCancelledMoreThanADayBefore() {
        assertThat(timeBasedRefundPolicy.refundFor(bookingPlan, List.of(VISIT), MONDAY_10_AM.minusDays(2)).getAmount()).isEqualByComparingTo("250.00");
    }

    @Test
    void timeBasedPolicyRefundsInFullExactlyADayBefore() {
        assertThat(timeBasedRefundPolicy.refundFor(bookingPlan, List.of(VISIT), MONDAY_10_AM.minusHours(24)).getAmount()).isEqualByComparingTo("250.00");
    }

    @Test
    void timeBasedPolicyRefundsHalfInsideTheLastDay() {
        assertThat(timeBasedRefundPolicy.refundFor(bookingPlan, List.of(VISIT), MONDAY_10_AM.minusHours(23)).getAmount()).isEqualByComparingTo("125.00");
    }

    @Test
    void policyBuildsOnePendingRefundForThePlanAndAllItsVisits() {
        Refund refund = timeBasedRefundPolicy.refundFor(bookingPlan, List.of(VISIT, NEXT_WEEK_VISIT), MONDAY_10_AM.minusDays(2));

        assertThat(refund.getBookingPlanId()).isEqualTo(3L);
        assertThat(refund.getBookingVisitIds()).containsExactly(11L, 12L);
        assertThat(refund.getStatus()).isEqualTo(RefundStatus.PENDING);
    }

    @Test
    void timeBasedPolicyAddsFullAndHalfAmountsPerVisit() {
        Refund refund = timeBasedRefundPolicy.refundFor(bookingPlan, List.of(VISIT, NEXT_WEEK_VISIT), MONDAY_10_AM.minusHours(1));

        assertThat(refund.getAmount()).isEqualByComparingTo("375.00");
    }

    @Test
    void fullPolicyAddsEveryVisitAmount() {
        Refund refund = fullRefundPolicy.refundFor(bookingPlan, List.of(VISIT, NEXT_WEEK_VISIT), MONDAY_10_AM.minusHours(1));

        assertThat(refund.getAmount()).isEqualByComparingTo("500.00");
    }

    @Test
    void factoryGivesThePolicyOfTheConfiguredType() {
        assertThat(factoryOf(RefundPolicyType.TIME_BASED, fullRefundPolicy, timeBasedRefundPolicy).refundPolicy()).isSameAs(timeBasedRefundPolicy);
    }

    @Test
    void factoryFailsWhenNoPolicyMatchesTheConfiguredType() {
        assertThatThrownBy(() -> factoryOf(RefundPolicyType.TIME_BASED, fullRefundPolicy).refundPolicy())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no refund policy found for type TIME_BASED");
    }

    private RefundPolicyFactory factoryOf(RefundPolicyType type, RefundPolicy... policies) {
        RefundPolicyFactory factory = new RefundPolicyFactory(List.of(policies));
        ReflectionTestUtils.setField(factory, "refundPolicyType", type);
        return factory;
    }
}
