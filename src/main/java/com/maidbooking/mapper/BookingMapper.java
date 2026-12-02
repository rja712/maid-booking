package com.maidbooking.mapper;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.response.BookMaidResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    BookMaidResponse toBookMaidResponse(BookingPlan bookingPlan);
}
