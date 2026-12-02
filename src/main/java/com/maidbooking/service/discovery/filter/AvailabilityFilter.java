package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingPlanStatus;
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

            Subquery<Long> busyMaidIds = query.subquery(Long.class);
            Root<BookingPlan> plan = busyMaidIds.from(BookingPlan.class);
            Join<BookingPlan, BookingVisit> visit = plan.join("visits");

            Predicate isVisitBooked = builder.equal(visit.get("status"), BookingVisitStatus.BOOKED);
            Predicate isPlanPaidOrBeingPaid = plan.get("status").in(BookingPlanStatus.CONFIRMED, BookingPlanStatus.TERMINATED, BookingPlanStatus.PAYMENT_IN_PROGRESS);
            Predicate isPlanPendingWithLiveHold = builder.and(
                    builder.equal(plan.get("status"), BookingPlanStatus.HELD),
                    builder.greaterThan(plan.get("holdExpiresAt"), LocalDateTime.now()));
            Predicate isPlanBlockingMaid = builder.or(isPlanPaidOrBeingPaid, isPlanPendingWithLiveHold);
            Predicate isVisitOverlapsWithOtherVisit = builder.and(
                    builder.lessThan(visit.get("startTime"), requestedEnd),
                    builder.greaterThan(visit.get("endTime"), requestedStart));

            busyMaidIds.select(plan.get("maidId")).where(
                    isVisitBooked,
                    isPlanBlockingMaid,
                    isVisitOverlapsWithOtherVisit);

            return builder.not(maid.get("id").in(busyMaidIds));
        };
    }
}
