package com.maidbooking.service.pricing;

import com.maidbooking.model.entity.Maid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class WeekendPricingStrategy implements PricingStrategy {

    private static final Set<DayOfWeek> WEEKEND = Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final StandardPricingStrategy standardPricing;

    @Value("${booking.pricing.weekend-surcharge-percent}")
    private int weekendSurchargePercent;

    @Override
    public PricingType getPricingType() {
        return PricingType.WEEKEND;
    }

    @Override
    public BigDecimal priceOf(Maid maid, LocalDateTime startTime, int durationInMinutes) {

        BigDecimal standardPrice = standardPricing.priceOf(maid, startTime, durationInMinutes);

        boolean isWeekend = WEEKEND.contains(startTime.getDayOfWeek());
        if (!isWeekend) {
            return standardPrice;
        }

        BigDecimal surcharge = standardPrice
                .multiply(BigDecimal.valueOf(weekendSurchargePercent))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);

        return standardPrice.add(surcharge);
    }
}
