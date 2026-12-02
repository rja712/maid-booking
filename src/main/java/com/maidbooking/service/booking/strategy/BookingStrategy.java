package com.maidbooking.service.booking.strategy;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.request.BookMaidRequest;

public interface BookingStrategy {

    BookingType type();

    Plan createPlan(BookMaidRequest request, Maid maid);
}
