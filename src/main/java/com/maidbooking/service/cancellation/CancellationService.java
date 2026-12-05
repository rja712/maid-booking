package com.maidbooking.service.cancellation;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.LockProvider;
import com.maidbooking.lock.LockProviderFactory;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.CancellationScope;
import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancelBookingResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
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
    private final MaidRepository maidRepository;
    private final RefundCreationHelper refundCreationHelper;
    private final LockProviderFactory lockProviderFactory;
    private final TransactionTemplate transactionTemplate;

    public CancelBookingResponse cancel(CancelBookingRequest request) {

        BookingPlan bookingPlan = switch (request.scope()) {
            case SINGLE_VISIT -> findBookingPlanByBookingVisitId(request.id());
            case WHOLE_PLAN -> findBookingPlanByBookingPlanId(request.id());
        };

        String lockKey = "maid:" + bookingPlan.getMaidId();
        LockProvider lockProvider = lockProviderFactory.lockProvider();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> cancel(bookingPlan.getMaidId(), bookingPlan.getId(), request));
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    private CancelBookingResponse cancel(Long maidId, Long bookingPlanId, CancelBookingRequest request) {

        lockMaidRow(maidId);
        BookingPlan bookingPlan = findBookingPlanByBookingPlanId(bookingPlanId);

        boolean isCancellable = bookingPlan.getStatus() == BookingPlanStatus.CONFIRMED;
        if (!isCancellable) {
            throw new ConflictException("booking plan " + bookingPlan.getId() + " is " + bookingPlan.getStatus() + ", only CONFIRMED plans can be cancelled");
        }

        LocalDateTime now = LocalDateTime.now();
        List<BookingVisit> visitsToCancel = bookingPlan.getVisits().stream()
                .filter(visit -> visit.getStatus() == BookingVisitStatus.BOOKED)
                .filter(visit -> visit.getStartTime().isAfter(now))
                .filter(visit -> request.scope() == CancellationScope.WHOLE_PLAN || visit.getId().equals(request.id()))
                .toList();

        if (visitsToCancel.isEmpty()) {
            return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), List.of(), BigDecimal.ZERO);
        }

        visitsToCancel.forEach(visit -> visit.setStatus(BookingVisitStatus.CANCELLED));

        boolean isRecurringPlanCancel = request.scope() == CancellationScope.WHOLE_PLAN;
        boolean isSingleVisitPlanCancel = bookingPlan.getBookingType() == BookingType.INSTANT || bookingPlan.getBookingType() == BookingType.SCHEDULED;
        if (isRecurringPlanCancel || isSingleVisitPlanCancel) {
            bookingPlan.setStatus(BookingPlanStatus.TERMINATED);
        }

        BigDecimal refundAmount = refundCreationHelper.createRefunds(bookingPlan, visitsToCancel, now);
        List<Long> cancelledVisitIds = visitsToCancel.stream().map(BookingVisit::getId).toList();

        return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), cancelledVisitIds, refundAmount);
    }

    private void lockMaidRow(Long maidId) {
        maidRepository
                .findWithLockById(maidId)
                .orElseThrow(() -> new NotFoundException("maid " + maidId + " not found"));
    }

    private BookingPlan findBookingPlanByBookingPlanId(Long bookingPlanId) {
        return bookingPlanRepository
                .findById(bookingPlanId)
                .orElseThrow(() -> new NotFoundException("booking plan " + bookingPlanId + " not found"));
    }

    private BookingPlan findBookingPlanByBookingVisitId(Long bookingVisitId) {
        return bookingPlanRepository
                .findByVisitsId(bookingVisitId)
                .orElseThrow(() -> new NotFoundException("booking visit " + bookingVisitId + " not found"));
    }
}
