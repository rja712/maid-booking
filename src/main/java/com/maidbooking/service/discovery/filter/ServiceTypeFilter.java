package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.SearchMaidsRequest;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

@Component
public class ServiceTypeFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (CollectionUtils.isEmpty(request.serviceTypes())) {
            return noCondition();
        }
        return (maid, query, builder) -> {

            query.distinct(true);
            Join<Maid, ServiceType> serviceType = maid.join("serviceTypes");
            return serviceType.in(request.serviceTypes());
        };
    }
}
