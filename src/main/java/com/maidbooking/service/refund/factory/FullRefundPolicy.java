package com.maidbooking.service.refund.factory;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class FullRefundPolicy implements RefundPolicy {

    @Override
    public RefundPolicyType getRefundPolicyType() {
        return RefundPolicyType.FULL;
    }

    @Override
    public Refund refundFor(BookingPlan bookingPlan, List<BookingVisit> visits, LocalDateTime cancelledAt) {

        BigDecimal refundAmount = visits.stream()
                .map(BookingVisit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new Refund(bookingPlan, visits, refundAmount);
    }
}
