package com.maidbooking.mapper;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.response.MaidResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MaidMapper {

    MaidResponse toResponse(Maid maid);
}
