package com.maidbooking.service.discovery.filter;

import com.maidbooking.model.entity.Booking;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.request.SearchMaidsRequest;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class AvailabilityFilter implements MaidFilter {

    private static final List<BookingStatus> UNAVAILABLE_STATUSES = List.of(BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED);

    @Override
    public Specification<Maid> toSpecification(SearchMaidsRequest request) {
        if (request.startTime() == null || request.endTime() == null) {
            return noCondition();
        }

        LocalDateTime requestedStart = request.startTime();
        LocalDateTime requestedEnd = request.endTime();

        return (maid, query, builder) -> {

            Subquery<Long> bookedMaidIds = query.subquery(Long.class);
            Root<Plan> plan = bookedMaidIds.from(Plan.class);
            Join<Plan, Booking> booking = plan.join("bookings");

            Predicate takesTheSlot = booking.get("status").in(UNAVAILABLE_STATUSES);
            Predicate overlapsRequestedTime = builder.and(
                    builder.lessThan(booking.get("startTime"), requestedEnd),
                    builder.greaterThan(booking.get("endTime"), requestedStart));

            bookedMaidIds.select(plan.get("maidId")).where(takesTheSlot, overlapsRequestedTime);

            return builder.not(maid.get("id").in(bookedMaidIds));
        };
    }
}
