package com.maidbooking.service.refund.policy;

import com.maidbooking.model.entity.BookingVisit;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface RefundPolicy {

    RefundPolicyType getRefundPolicyType();

    BigDecimal refundFor(BookingVisit visit, LocalDateTime cancelledAt);
}
