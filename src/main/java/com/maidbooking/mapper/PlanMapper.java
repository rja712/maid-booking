package com.maidbooking.mapper;

import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.response.PlanResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PlanMapper {

    PlanResponse toResponse(Plan plan);
}
