package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;

public interface BookingStrategy {

    BookingType type();

    BookingPlan createBookingPlan(BookMaidRequest request, Maid maid);
}
