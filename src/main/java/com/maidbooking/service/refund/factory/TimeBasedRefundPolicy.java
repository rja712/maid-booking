package com.maidbooking.service.refund.factory;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class TimeBasedRefundPolicy implements RefundPolicy {

    private static final BigDecimal HALF = new BigDecimal("0.5");

    @Value("${booking.refund.full-refund-before}")
    private Duration fullRefundBefore;

    @Override
    public RefundPolicyType getRefundPolicyType() {
        return RefundPolicyType.TIME_BASED;
    }

    @Override
    public Refund refundFor(BookingPlan bookingPlan, List<BookingVisit> visits, LocalDateTime cancelledAt) {

        BigDecimal refundAmount = visits.stream()
                .map(visit -> refundAmountFor(visit, cancelledAt))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new Refund(bookingPlan, visits, refundAmount);
    }

    private BigDecimal refundAmountFor(BookingVisit visit, LocalDateTime cancelledAt) {

        LocalDateTime fullRefundDeadline = visit.getStartTime().minus(fullRefundBefore);
        boolean isCancelledEarly = !cancelledAt.isAfter(fullRefundDeadline);

        if (isCancelledEarly) {
            return visit.getAmount();
        }

        return visit.getAmount().multiply(HALF).setScale(2, RoundingMode.HALF_UP);
    }
}
