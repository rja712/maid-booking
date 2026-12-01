package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.SearchMaidsRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class LocalityFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.locality() == null) {
            return noCondition();
        }
        return (maid, query, builder) -> builder.equal(builder.lower(maid.get("locality")), request.locality().toLowerCase());
    }
}
