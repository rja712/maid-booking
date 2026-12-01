package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.SearchMaidsRequest;
import org.springframework.data.jpa.domain.Specification;

public interface MaidFilter {

    Specification<Maid> toSpecification(SearchMaidsRequest request);

    default Specification<Maid> noCondition() {
        return (maid, query, builder) -> builder.conjunction();
    }
}
