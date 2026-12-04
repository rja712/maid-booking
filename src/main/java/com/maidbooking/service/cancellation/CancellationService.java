package com.maidbooking.service.cancellation;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.LockProvider;
import com.maidbooking.lock.LockProviderFactory;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.CancellationScope;
import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancelBookingResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.service.refund.RefundCreationHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CancellationService {

    private final BookingPlanRepository bookingPlanRepository;
    private final RefundCreationHelper refundCreationHelper;
    private final LockProviderFactory lockProviderFactory;
    private final TransactionTemplate transactionTemplate;

    public CancelBookingResponse cancel(CancelBookingRequest request) {

        BookingPlan bookingPlan = switch (request.scope()) {
            case SINGLE_VISIT -> bookingPlanRepository
                    .findByVisitsId(request.id())
                    .orElseThrow(() -> new NotFoundException("booking visit " + request.id() + " not found"));
            case WHOLE_PLAN -> findBookingPlan(request.id());
        };

        String lockKey = "maid:" + bookingPlan.getMaidId();
        LockProvider lockProvider = lockProviderFactory.lockProvider();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> cancel(bookingPlan.getId(), request));
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    private CancelBookingResponse cancel(Long bookingPlanId, CancelBookingRequest request) {

        BookingPlan bookingPlan = findBookingPlan(bookingPlanId);

        boolean isCancellable = bookingPlan.getStatus() == BookingPlanStatus.CONFIRMED || bookingPlan.getStatus() == BookingPlanStatus.TERMINATED;
        if (!isCancellable) {
            throw new ConflictException("booking plan " + bookingPlan.getId() + " is " + bookingPlan.getStatus() + ", only CONFIRMED or TERMINATED plans can be cancelled");
        }

        LocalDateTime now = LocalDateTime.now();
        List<BookingVisit> futureVisits = bookingPlan.getVisits().stream()
                .filter(visit -> visit.getStatus() == BookingVisitStatus.BOOKED)
                .filter(visit -> visit.getStartTime().isAfter(now))
                .filter(visit -> request.scope() == CancellationScope.WHOLE_PLAN || visit.getId().equals(request.id()))
                .toList();

        if (futureVisits.isEmpty()) {
            return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), List.of(), BigDecimal.ZERO);
        }

        futureVisits.forEach(visit -> visit.setStatus(BookingVisitStatus.CANCELLED));

        boolean isWholePlanCancel = request.scope() == CancellationScope.WHOLE_PLAN;
        if (isWholePlanCancel) {
            bookingPlan.setStatus(BookingPlanStatus.TERMINATED);
        }

        BigDecimal refundAmount = refundCreationHelper.createRefunds(bookingPlan, futureVisits, now);

        return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), futureVisits.stream().map(BookingVisit::getId).toList(), refundAmount);
    }

    private BookingPlan findBookingPlan(Long bookingPlanId) {
        return bookingPlanRepository
                .findById(bookingPlanId)
                .orElseThrow(() -> new NotFoundException("booking plan " + bookingPlanId + " not found"));
    }
}
