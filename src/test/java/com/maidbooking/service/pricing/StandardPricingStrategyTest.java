package com.maidbooking.service.pricing;

import com.maidbooking.model.entity.Maid;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class StandardPricingStrategyTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final LocalDateTime SATURDAY_10_AM = MONDAY_10_AM.plusDays(5);

    private final StandardPricingStrategy pricing = new StandardPricingStrategy();

    @Test
    void typeIsStandard() {
        assertThat(pricing.getPricingType()).isEqualTo(PricingType.STANDARD);
    }

    @Test
    void priceIsPricePerHourTimesHours() {
        assertThat(pricing.priceOf(maidCharging(200), MONDAY_10_AM, 90)).isEqualByComparingTo("300.00");
    }

    @Test
    void priceIsRoundedToTwoDecimals() {
        assertThat(pricing.priceOf(maidCharging(100), MONDAY_10_AM, 20)).isEqualByComparingTo("33.33");
    }

    @Test
    void weekendCostsTheSameAsWeekday() {
        assertThat(pricing.priceOf(maidCharging(200), SATURDAY_10_AM, 60)).isEqualByComparingTo("200.00");
    }

    private Maid maidCharging(int pricePerHour) {
        Maid maid = new Maid();
        maid.setPricePerHour(BigDecimal.valueOf(pricePerHour));
        return maid;
    }
}
