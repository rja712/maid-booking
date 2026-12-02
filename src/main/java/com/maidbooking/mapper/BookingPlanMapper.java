package com.maidbooking.mapper;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.response.BookingPlanResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BookingPlanMapper {

    BookingPlanResponse toResponse(BookingPlan bookingPlan);
}
