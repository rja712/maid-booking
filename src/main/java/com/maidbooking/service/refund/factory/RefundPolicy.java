package com.maidbooking.service.refund.factory;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;

import java.time.LocalDateTime;

public interface RefundPolicy {

    RefundPolicyType getRefundPolicyType();

    Refund refundFor(BookingPlan bookingPlan, BookingVisit visit, LocalDateTime cancelledAt);
}
