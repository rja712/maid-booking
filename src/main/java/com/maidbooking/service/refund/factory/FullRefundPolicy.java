package com.maidbooking.service.refund.factory;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class FullRefundPolicy implements RefundPolicy {

    @Override
    public RefundPolicyType getRefundPolicyType() {
        return RefundPolicyType.FULL;
    }

    @Override
    public Refund refundFor(BookingPlan bookingPlan, BookingVisit visit, LocalDateTime cancelledAt) {
        return new Refund(bookingPlan, visit, visit.getAmount());
    }
}
