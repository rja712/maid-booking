package com.maidbooking.model.response;

import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;

import java.util.List;

public record BookingResponse(
        String id,
        String customerId,
        String maidId,
        ServiceType serviceType,
        BookingType bookingType,
        BookingStatus status,
        List<BookingOccurrenceResponse> occurrences) {
}
