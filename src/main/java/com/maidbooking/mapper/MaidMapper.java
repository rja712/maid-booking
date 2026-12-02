package com.maidbooking.mapper;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.AddMaidRequest;
import com.maidbooking.model.response.AddMaidResponse;
import com.maidbooking.model.response.SearchMaidsResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MaidMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rating", ignore = true)
    Maid toEntity(AddMaidRequest request);

    AddMaidResponse toAddMaidResponse(Maid maid);

    SearchMaidsResponse toSearchMaidsResponse(Maid maid);
}
