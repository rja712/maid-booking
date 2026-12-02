package com.maidbooking.mapper;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.response.BookingResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    BookingResponse toBookMaidResponse(BookingPlan bookingPlan);
}
