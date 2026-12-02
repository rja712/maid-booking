package com.maidbooking.service.pricing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingStrategyFactoryTest {

    private final StandardPricingStrategy standardPricing = new StandardPricingStrategy();
    private final WeekendPricingStrategy weekendPricing = new WeekendPricingStrategy(standardPricing);

    @Test
    void givesTheStrategyOfTheConfiguredType() {
        PricingStrategyFactory factory = new PricingStrategyFactory(List.of(standardPricing, weekendPricing), PricingType.WEEKEND);

        assertThat(factory.pricingStrategy()).isSameAs(weekendPricing);
    }

    @Test
    void failsAtStartupWhenNoStrategyMatchesTheConfiguredType() {
        assertThatThrownBy(() -> new PricingStrategyFactory(List.of(standardPricing), PricingType.WEEKEND))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no pricing strategy found for type WEEKEND");
    }
}
