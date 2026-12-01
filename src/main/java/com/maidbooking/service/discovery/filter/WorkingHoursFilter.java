package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.WorkingHours;
import com.maidbooking.model.request.SearchMaidsRequest;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class WorkingHoursFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.startTime() == null || request.endTime() == null) {
            return noCondition();
        }
        return (maid, query, builder) -> {

            query.distinct(true);

            Join<Maid, WorkingHours> hours = maid.join("workingHours");

            return builder.and(
                    builder.equal(hours.get("dayOfWeek"), request.startTime().getDayOfWeek()),
                    builder.lessThanOrEqualTo(hours.get("startTime"), request.startTime().toLocalTime()),
                    builder.greaterThanOrEqualTo(hours.get("endTime"), request.endTime().toLocalTime()));
        };
    }
}
