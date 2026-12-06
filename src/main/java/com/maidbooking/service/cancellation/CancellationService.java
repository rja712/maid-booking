package com.maidbooking.service.cancellation;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.CancellationScope;
import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancelBookingResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.refund.factory.RefundPolicy;
import com.maidbooking.service.refund.factory.RefundPolicyFactory;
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
    private final RefundRepository refundRepository;
    private final RefundPolicyFactory refundPolicyFactory;
    private final LockProviderFactory lockProviderFactory;
    private final TransactionTemplate transactionTemplate;

    public CancelBookingResponse cancel(CancelBookingRequest request) {

        BookingPlan bookingPlan = findBookingPlan(request);
        Long maidId = bookingPlan.getMaidId();
        String lockKey = "maid:" + maidId;
        LockProvider lockProvider = lockProviderFactory.lockProvider();
        RefundPolicy refundPolicy = refundPolicyFactory.refundPolicy();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> cancelUnderLock(maidId, bookingPlan.getId(), request, refundPolicy));
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    private CancelBookingResponse cancelUnderLock(Long maidId, Long bookingPlanId, CancelBookingRequest request, RefundPolicy refundPolicy) {

        lockMaidRow(maidId);

        BookingPlan bookingPlan = findBookingPlanByBookingPlanId(bookingPlanId);

        boolean isCancellable = bookingPlan.getStatus() == BookingPlanStatus.CONFIRMED;
        if (!isCancellable) {
            throw new ConflictException("booking plan " + bookingPlan.getId() + " is " + bookingPlan.getStatus() + ", only CONFIRMED plans can be cancelled");
        }

        LocalDateTime currentDateTime = LocalDateTime.now();

        List<BookingVisit> cancelVisitList = bookingPlan.getVisits().stream()
                .filter(visit -> visit.getStatus() == BookingVisitStatus.BOOKED)
                .filter(visit -> visit.getStartTime().isAfter(currentDateTime))
                .filter(visit -> request.scope() == CancellationScope.WHOLE_PLAN || visit.getId().equals(request.id()))
                .toList();

        if (cancelVisitList.isEmpty()) {
            return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), List.of(), BigDecimal.ZERO);
        }

        cancelVisitList.forEach(visit -> visit.setStatus(BookingVisitStatus.CANCELLED));

        boolean isWholePlanCancel = request.scope() == CancellationScope.WHOLE_PLAN;
        boolean isSingleVisitPlan = bookingPlan.getBookingType() == BookingType.INSTANT || bookingPlan.getBookingType() == BookingType.SCHEDULED;
        if (isWholePlanCancel || isSingleVisitPlan) {
            bookingPlan.setStatus(BookingPlanStatus.TERMINATED);
        }

        List<Refund> refundList = cancelVisitList.stream()
                .map(visit -> refundPolicy.refundFor(bookingPlan, visit, currentDateTime))
                .filter(refund -> refund.getAmount().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        if (refundList.isEmpty()) {
            return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), getCancelVisitIdList(cancelVisitList), BigDecimal.ZERO);
        }

        refundRepository.saveAll(refundList);

        List<Long> cancelledVisitIds = getCancelVisitIdList(cancelVisitList);
        BigDecimal refundAmount = calculateTotalRefundAmount(refundList);

        return new CancelBookingResponse(bookingPlanId, bookingPlan.getStatus(), cancelledVisitIds, refundAmount);
    }

    private List<Long> getCancelVisitIdList(List<BookingVisit> cancelVisitList) {
        return cancelVisitList.stream().map(BookingVisit::getId).toList();
    }

    private BigDecimal calculateTotalRefundAmount(List<Refund> refunds) {
        return refunds.stream()
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void lockMaidRow(Long maidId) {
        maidRepository
                .findWithLockById(maidId)
                .orElseThrow(() -> new NotFoundException("maid " + maidId + " not found"));
    }

    private BookingPlan findBookingPlan(CancelBookingRequest request) {
        return switch (request.scope()) {
            case SINGLE_VISIT -> findBookingPlanByBookingVisitId(request.id());
            case WHOLE_PLAN -> findBookingPlanByBookingPlanId(request.id());
        };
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
