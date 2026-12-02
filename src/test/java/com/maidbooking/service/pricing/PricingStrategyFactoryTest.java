package com.maidbooking.service.pricing;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingStrategyFactoryTest {

    private final StandardPricingStrategy standardPricing = new StandardPricingStrategy();
    private final WeekendPricingStrategy weekendPricing = new WeekendPricingStrategy(standardPricing);

    @Test
    void givesTheStrategyOfTheConfiguredType() {
        assertThat(factoryOf(PricingType.WEEKEND, standardPricing, weekendPricing).pricingStrategy()).isSameAs(weekendPricing);
    }

    @Test
    void failsWhenNoStrategyMatchesTheConfiguredType() {
        assertThatThrownBy(() -> factoryOf(PricingType.WEEKEND, standardPricing).pricingStrategy())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no pricing strategy found for type WEEKEND");
    }

    private PricingStrategyFactory factoryOf(PricingType pricingType, PricingStrategy... strategies) {
        PricingStrategyFactory factory = new PricingStrategyFactory(List.of(strategies));
        ReflectionTestUtils.setField(factory, "pricingType", pricingType);
        return factory;
    }
}
