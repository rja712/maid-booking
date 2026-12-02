package com.maidbooking.service.refund;

import com.maidbooking.model.entity.BookingVisit;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RefundPolicyTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final BookingVisit VISIT = new BookingVisit(MONDAY_10_AM, 60, new BigDecimal("250.00"));

    private final FullRefundPolicy fullRefundPolicy = new FullRefundPolicy();
    private final TimeBasedRefundPolicy timeBasedRefundPolicy = new TimeBasedRefundPolicy();

    {
        ReflectionTestUtils.setField(timeBasedRefundPolicy, "fullRefundBefore", Duration.ofHours(24));
    }

    @Test
    void fullPolicyRefundsTheWholeVisitEvenAnHourBefore() {
        assertThat(fullRefundPolicy.refundFor(VISIT, MONDAY_10_AM.minusHours(1))).isEqualByComparingTo("250.00");
    }

    @Test
    void timeBasedPolicyRefundsInFullWhenCancelledMoreThanADayBefore() {
        assertThat(timeBasedRefundPolicy.refundFor(VISIT, MONDAY_10_AM.minusDays(2))).isEqualByComparingTo("250.00");
    }

    @Test
    void timeBasedPolicyRefundsInFullExactlyADayBefore() {
        assertThat(timeBasedRefundPolicy.refundFor(VISIT, MONDAY_10_AM.minusHours(24))).isEqualByComparingTo("250.00");
    }

    @Test
    void timeBasedPolicyRefundsHalfInsideTheLastDay() {
        assertThat(timeBasedRefundPolicy.refundFor(VISIT, MONDAY_10_AM.minusHours(23))).isEqualByComparingTo("125.00");
    }

    @Test
    void factoryGivesThePolicyOfTheConfiguredType() {
        RefundPolicyFactory factory = factoryOf(RefundPolicyType.TIME_BASED, fullRefundPolicy, timeBasedRefundPolicy);
        factory.selectActivePolicy();

        assertThat(factory.refundPolicy()).isSameAs(timeBasedRefundPolicy);
    }

    @Test
    void factoryFailsAtStartupWhenNoPolicyMatchesTheConfiguredType() {
        assertThatThrownBy(() -> factoryOf(RefundPolicyType.TIME_BASED, fullRefundPolicy).selectActivePolicy())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no refund policy found for type TIME_BASED");
    }

    private RefundPolicyFactory factoryOf(RefundPolicyType type, RefundPolicy... policies) {
        RefundPolicyFactory factory = new RefundPolicyFactory(List.of(policies));
        ReflectionTestUtils.setField(factory, "type", type);
        return factory;
    }
}
