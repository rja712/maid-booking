package com.maidbooking.model.response;

import com.maidbooking.model.enums.BookingPlanStatus;

import java.math.BigDecimal;
import java.util.List;

public record CancelBookingResponse(

        Long bookingPlanId,

        BookingPlanStatus bookingPlanStatus,

        List<Long> cancelledVisitIds,

        BigDecimal refundAmount) {
}
