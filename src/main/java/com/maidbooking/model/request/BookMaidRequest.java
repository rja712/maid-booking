package com.maidbooking.model.request;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookMaidRequest(

        String customerId,

        Long maidId,

        ServiceType serviceType,

        BookingType bookingType,

        LocalDateTime startTime,

        int durationInMinutes,

        String cronExpression,

        LocalDate endDate) {
}
