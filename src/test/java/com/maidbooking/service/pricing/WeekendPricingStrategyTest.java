package com.maidbooking.service.pricing;

import com.maidbooking.model.entity.Maid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class WeekendPricingStrategyTest {

    private static final LocalDateTime FRIDAY_10_AM = LocalDateTime.of(2027, 1, 8, 10, 0);
    private static final LocalDateTime SATURDAY_10_AM = FRIDAY_10_AM.plusDays(1);
    private static final LocalDateTime SUNDAY_10_AM = FRIDAY_10_AM.plusDays(2);

    private WeekendPricingStrategy pricing;

    @BeforeEach
    void setUp() {
        pricing = new WeekendPricingStrategy(new StandardPricingStrategy());
        ReflectionTestUtils.setField(pricing, "weekendSurchargePercent", 20);
    }

    @Test
    void typeIsWeekend() {
        assertThat(pricing.getPricingType()).isEqualTo(PricingType.WEEKEND);
    }

    @Test
    void weekdayCostsTheStandardPrice() {
        assertThat(pricing.priceOf(maidCharging(200), FRIDAY_10_AM, 60)).isEqualByComparingTo("200.00");
    }

    @Test
    void saturdayAddsTheSurcharge() {
        assertThat(pricing.priceOf(maidCharging(200), SATURDAY_10_AM, 60)).isEqualByComparingTo("240.00");
    }

    @Test
    void sundayAddsTheSurcharge() {
        assertThat(pricing.priceOf(maidCharging(200), SUNDAY_10_AM, 90)).isEqualByComparingTo("360.00");
    }

    private Maid maidCharging(int pricePerHour) {
        Maid maid = new Maid();
        maid.setPricePerHour(BigDecimal.valueOf(pricePerHour));
        return maid;
    }
}
