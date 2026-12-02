package com.maidbooking.service.discovery;

import com.maidbooking.mapper.MaidMapper;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.SearchMaidsRequest;
import com.maidbooking.model.response.SearchMaidsResponse;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.service.discovery.filter.MaidFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MaidDiscoveryService {

    private final MaidRepository maidRepository;
    private final List<MaidFilter> filters;
    private final MaidMapper maidMapper;

    public List<SearchMaidsResponse> searchMaids(SearchMaidsRequest request) {

        Specification<Maid> specification = Specification.allOf(filters.stream()
                .map(filter -> filter.toSpecification(request))
                .toList());

        return maidRepository.findAll(specification)
                .stream()
                .map(maidMapper::toSearchMaidsResponse)
                .toList();
    }
}
