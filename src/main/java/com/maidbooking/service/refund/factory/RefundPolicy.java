package com.maidbooking.service.refund.factory;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;

import java.time.LocalDateTime;
import java.util.List;

public interface RefundPolicy {

    RefundPolicyType getRefundPolicyType();

    Refund refundFor(BookingPlan bookingPlan, List<BookingVisit> visits, LocalDateTime cancelledAt);
}
