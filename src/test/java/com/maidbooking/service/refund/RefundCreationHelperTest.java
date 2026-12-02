package com.maidbooking.service.refund;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.refund.policy.RefundPolicy;
import com.maidbooking.service.refund.policy.RefundPolicyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundCreationHelperTest {

    private static final Long PLAN_ID = 3L;
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 9, 0);

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private RefundPolicyFactory refundPolicyFactory;

    @Mock
    private RefundPolicy refundPolicy;

    @InjectMocks
    private RefundCreationHelper refundCreationHelper;

    private final BookingPlan bookingPlan = new BookingPlan();
    private final BookingVisit mondayVisit = visit(11L);
    private final BookingVisit tuesdayVisit = visit(12L);

    @BeforeEach
    void setUp() {
        bookingPlan.setId(PLAN_ID);
        when(refundPolicyFactory.refundPolicy()).thenReturn(refundPolicy);
    }

    @Test
    void savesOneUnpaidRefundPerVisitAndReturnsTheTotal() {
        when(refundPolicy.refundFor(any(), any())).thenReturn(BigDecimal.valueOf(250));

        BigDecimal totalRefundAmount = refundCreationHelper.createRefunds(bookingPlan, List.of(mondayVisit, tuesdayVisit), NOW);

        assertThat(totalRefundAmount).isEqualByComparingTo("500");
        assertThat(savedRefunds()).extracting(Refund::getBookingVisitId).containsExactly(11L, 12L);
        assertThat(savedRefunds()).extracting(Refund::getBookingPlanId).containsOnly(PLAN_ID);
        assertThat(savedRefunds()).extracting(Refund::getStatus).containsOnly(RefundStatus.PENDING);
    }

    @Test
    void skipsVisitsWithNothingToRefund() {
        when(refundPolicy.refundFor(mondayVisit, NOW)).thenReturn(BigDecimal.ZERO);
        when(refundPolicy.refundFor(tuesdayVisit, NOW)).thenReturn(BigDecimal.valueOf(125));

        BigDecimal totalRefundAmount = refundCreationHelper.createRefunds(bookingPlan, List.of(mondayVisit, tuesdayVisit), NOW);

        assertThat(totalRefundAmount).isEqualByComparingTo("125");
        assertThat(savedRefunds()).extracting(Refund::getBookingVisitId).containsExactly(12L);
    }

    @Test
    void nothingToRefundSavesNoRefund() {
        when(refundPolicy.refundFor(any(), any())).thenReturn(BigDecimal.ZERO);

        BigDecimal totalRefundAmount = refundCreationHelper.createRefunds(bookingPlan, List.of(mondayVisit), NOW);

        assertThat(totalRefundAmount).isEqualByComparingTo("0");
        assertThat(savedRefunds()).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private List<Refund> savedRefunds() {
        ArgumentCaptor<List<Refund>> savedRefunds = ArgumentCaptor.forClass(List.class);
        verify(refundRepository).saveAll(savedRefunds.capture());
        return savedRefunds.getValue();
    }

    private static BookingVisit visit(Long id) {
        BookingVisit visit = new BookingVisit(NOW.plusWeeks(1), 60, BigDecimal.valueOf(250));
        visit.setId(id);
        return visit;
    }
}
