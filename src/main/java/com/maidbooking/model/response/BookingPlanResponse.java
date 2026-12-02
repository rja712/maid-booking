package com.maidbooking.model.response;

import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;

import java.util.List;

public record BookingPlanResponse(

        Long id,

        String customerId,

        Long maidId,

        ServiceType serviceType,

        BookingType bookingType,

        BookingStatus status,

        List<BookingVisitResponse> visits) {
}
