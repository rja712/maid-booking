package com.maidbooking.service.pricing;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PricingStrategyFactory {

    private final List<PricingStrategy> strategies;

    @Value("${booking.pricing.type}")
    private PricingType pricingType;

    public PricingStrategy pricingStrategy() {
        return strategies.stream()
                .filter(strategy -> strategy.getPricingType() == pricingType)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no pricing strategy found for type " + pricingType));
    }
}
