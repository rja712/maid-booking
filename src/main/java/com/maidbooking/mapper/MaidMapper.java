package com.maidbooking.mapper;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.AddMaidRequest;
import com.maidbooking.model.response.MaidResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MaidMapper {

    MaidResponse toResponse(Maid maid);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rating", ignore = true)
    Maid toEntity(AddMaidRequest request);
}
