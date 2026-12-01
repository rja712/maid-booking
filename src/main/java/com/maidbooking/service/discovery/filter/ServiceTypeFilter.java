package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.SearchMaidsRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class ServiceTypeFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.serviceType() == null) {
            return noCondition();
        }
        return (maid, query, builder) -> builder.isMember(request.serviceType(), maid.get("serviceTypes"));
    }
}
