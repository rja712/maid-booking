package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.AvailabilityWindow;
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
            Join<Maid, AvailabilityWindow> window = maid.join("availabilityWindows");
            return builder.and(
                    builder.equal(window.get("dayOfWeek"), request.startTime().getDayOfWeek()),
                    builder.lessThanOrEqualTo(window.get("startTime"), request.startTime().toLocalTime()),
                    builder.greaterThanOrEqualTo(window.get("endTime"), request.endTime().toLocalTime()));
        };
    }
}
