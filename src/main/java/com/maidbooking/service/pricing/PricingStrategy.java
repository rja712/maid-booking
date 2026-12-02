package com.maidbooking.service.pricing;

import com.maidbooking.model.entity.Maid;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PricingStrategy {

    PricingType getPricingType();

    BigDecimal priceOf(Maid maid, LocalDateTime startTime, int durationInMinutes);
}
