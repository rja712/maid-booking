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
        if (request.date() == null || request.startTime() == null || request.endTime() == null) {
            return noCondition();
        }

        LocalDateTime slotStart = request.date().atTime(request.startTime());
        LocalDateTime slotEnd = request.date().atTime(request.endTime());
        LocalDateTime now = LocalDateTime.now();

        return (maid, query, builder) -> {

            Subquery<Long> busyVisitIds = query.subquery(Long.class);
            Root<BookingPlan> plan = busyVisitIds.from(BookingPlan.class);
            Join<BookingPlan, BookingVisit> visit = plan.join("visits");

            Predicate isThisMaid = builder.equal(plan.get("maidId"), maid.get("id"));

            Predicate isVisitBooked = builder.equal(visit.get("status"), BookingVisitStatus.BOOKED);
            Predicate startsBeforeSlotEnds = builder.lessThan(visit.get("startTime"), slotEnd);
            Predicate endsAfterSlotStarts = builder.greaterThan(visit.get("endTime"), slotStart);

            Predicate isPaidOrPaying = plan.get("status").in(BookingPlanStatus.CONFIRMED, BookingPlanStatus.PAYMENT_IN_PROGRESS);
            Predicate isReserved = builder.equal(plan.get("status"), BookingPlanStatus.RESERVED);
            Predicate isHoldLive = builder.greaterThan(plan.get("holdExpiresAt"), now);
            Predicate isReservedAndLive = builder.and(isReserved, isHoldLive);
            Predicate isPlanActive = builder.or(isPaidOrPaying, isReservedAndLive);

            busyVisitIds.select(visit.get("id")).where(isThisMaid, isVisitBooked, startsBeforeSlotEnds, endsAfterSlotStarts, isPlanActive);

            Predicate isBusy = builder.exists(busyVisitIds);
            return builder.not(isBusy);
        };
    }
}
