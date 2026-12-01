package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.SearchMaidsRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class MinRatingFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.minRating() == null) {
            return noCondition();
        }
        return (maid, query, builder) -> builder.greaterThanOrEqualTo(maid.get("rating"), request.minRating());
    }
}
