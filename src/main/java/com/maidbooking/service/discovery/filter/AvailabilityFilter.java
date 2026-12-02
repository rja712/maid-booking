package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.request.SearchMaidsRequest;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AvailabilityFilter implements MaidFilter {

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.startTime() == null || request.endTime() == null) {
            return noCondition();
        }

        LocalDateTime requestedStart = request.startTime();
        LocalDateTime requestedEnd = request.endTime();

        return (maid, query, builder) -> {

            Subquery<Long> bookedMaidIds = query.subquery(Long.class);
            Root<BookingPlan> bookingPlan = bookedMaidIds.from(BookingPlan.class);
            Join<BookingPlan, BookingVisit> visit = bookingPlan.join("visits");

            Predicate isActiveVisit = visit.get("status").in(BookingStatus.ACTIVE_STATUSES);
            Predicate overlapsRequestedTime = builder.and(
                    builder.lessThan(visit.get("startTime"), requestedEnd),
                    builder.greaterThan(visit.get("endTime"), requestedStart));

            bookedMaidIds.select(bookingPlan.get("maidId")).where(isActiveVisit, overlapsRequestedTime);

            return builder.not(maid.get("id").in(bookedMaidIds));
        };
    }
}
