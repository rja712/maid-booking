package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;

public interface BookingStrategy {

    BookingType type();

    PlanDraft draft(BookMaidRequest request);
}
