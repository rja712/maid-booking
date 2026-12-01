package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.WorkingHours;
import com.maidbooking.model.request.SearchMaidsRequest;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class WorkingDayFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.date() == null) {
            return noCondition();
        }
        return (maid, query, builder) -> {

            query.distinct(true);

            Join<Maid, WorkingHours> hours = maid.join("workingHours");

            return builder.equal(hours.get("dayOfWeek"), request.date().getDayOfWeek());
        };
    }
}
