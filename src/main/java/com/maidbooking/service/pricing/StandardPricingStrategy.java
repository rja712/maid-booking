package com.maidbooking.service.pricing;

import com.maidbooking.model.entity.Maid;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Component
public class StandardPricingStrategy implements PricingStrategy {

    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);

    @Override
    public PricingType getPricingType() {
        return PricingType.STANDARD;
    }

    @Override
    public BigDecimal priceOf(Maid maid, LocalDateTime startTime, int durationInMinutes) {
        return maid.getPricePerHour()
                .multiply(BigDecimal.valueOf(durationInMinutes))
                .divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
    }
}
