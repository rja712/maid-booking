package com.maidbooking.mapper;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.CreateMaidRequest;
import com.maidbooking.model.response.CreateMaidResponse;
import com.maidbooking.model.response.SearchMaidsResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MaidMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rating", ignore = true)
    Maid toEntity(CreateMaidRequest request);

    CreateMaidResponse toCreateMaidResponse(Maid maid);

    SearchMaidsResponse toSearchMaidsResponse(Maid maid);
}
