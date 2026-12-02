package com.maidbooking.service.pricing;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PricingStrategyFactory {

    private final PricingStrategy activeStrategy;

    public PricingStrategyFactory(List<PricingStrategy> strategies, @Value("${booking.pricing.type}") PricingType type) {
        this.activeStrategy = strategies.stream()
                .filter(strategy -> strategy.getPricingType() == type)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no pricing strategy found for type " + type));
    }

    public PricingStrategy pricingStrategy() {
        return activeStrategy;
    }
}
