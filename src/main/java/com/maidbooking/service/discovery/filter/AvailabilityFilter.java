package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingVisitStatus;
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

            Predicate isConfirmed = builder.equal(visit.get("status"), BookingVisitStatus.CONFIRMED);
            Predicate isHeldForPayment = builder.and(
                    builder.equal(visit.get("status"), BookingVisitStatus.PENDING),
                    builder.greaterThan(bookingPlan.get("holdExpiresAt"), LocalDateTime.now()));
            Predicate isMaidBusy = builder.or(isConfirmed, isHeldForPayment);
            Predicate isMaidSlotOverlapping = builder.and(
                    builder.lessThan(visit.get("startTime"), requestedEnd),
                    builder.greaterThan(visit.get("endTime"), requestedStart));

            Predicate isMaidUnavailable = builder.and(isMaidBusy, isMaidSlotOverlapping);

            bookedMaidIds.select(bookingPlan.get("maidId")).where(isMaidUnavailable);

            return builder.not(maid.get("id").in(bookedMaidIds));
        };
    }
}
