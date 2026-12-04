package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.WorkingHours;
import com.maidbooking.model.request.SearchMaidsRequest;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class WorkingHoursFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.date() == null) {
            return noCondition();
        }
        return (maid, query, builder) -> {

            query.distinct(true);
            Join<Maid, WorkingHours> hours = maid.join("workingHours");

            Predicate isWorkingDay = builder.equal(hours.get("dayOfWeek"), request.date().getDayOfWeek());
            boolean hasTimeRange = request.startTime() != null && request.endTime() != null;
            if (!hasTimeRange) {
                return isWorkingDay;
            }

            Predicate startsBeforeRequestedStart = builder.lessThanOrEqualTo(hours.get("startTime"), request.startTime());
            Predicate endsAfterRequestedEnd = builder.greaterThanOrEqualTo(hours.get("endTime"), request.endTime());
            Predicate isWorkingInRequestedSlot = builder.and(isWorkingDay, startsBeforeRequestedStart, endsAfterRequestedEnd);

            return isWorkingInRequestedSlot;
        };
    }
}
