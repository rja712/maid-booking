package com.maidbooking.model.request;

import com.maidbooking.model.entity.RecurrenceRule;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;

import java.time.LocalDateTime;

public record BookMaidRequest(
        String customerId,
        String maidId,
        ServiceType serviceType,
        BookingType bookingType,
        LocalDateTime startTime,
        int durationInMinutes,
        RecurrenceRule recurrenceRule) {
}
