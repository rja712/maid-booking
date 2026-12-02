package com.maidbooking.service.refund.policy;

import com.maidbooking.model.entity.BookingVisit;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class FullRefundPolicy implements RefundPolicy {

    @Override
    public RefundPolicyType getRefundPolicyType() {
        return RefundPolicyType.FULL;
    }

    @Override
    public BigDecimal refundFor(BookingVisit visit, LocalDateTime cancelledAt) {
        return visit.getAmount();
    }
}
