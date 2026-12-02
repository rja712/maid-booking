package com.maidbooking.service.refund;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.refund.policy.RefundPolicy;
import com.maidbooking.service.refund.policy.RefundPolicyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RefundCreationHelper {

    private final RefundRepository refundRepository;
    private final RefundPolicyFactory refundPolicyFactory;

    public BigDecimal createRefunds(BookingPlan bookingPlan, List<BookingVisit> cancelledVisits, LocalDateTime cancelledAt) {

        RefundPolicy refundPolicy = refundPolicyFactory.refundPolicy();

        List<Refund> refunds = cancelledVisits.stream()
                .map(visit -> new Refund(bookingPlan, visit, refundPolicy.refundFor(visit, cancelledAt)))
                .filter(refund -> refund.getAmount().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        refundRepository.saveAll(refunds);

        return refunds.stream()
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
