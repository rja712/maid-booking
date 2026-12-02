package com.maidbooking.repository;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BookingPlanRepositoryTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final LocalDateTime MONDAY_12_PM = MONDAY_10_AM.plusHours(2);
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 9, 0);
    private static final LocalDateTime LIVE_HOLD = NOW.plusMinutes(10);
    private static final LocalDateTime EXPIRED_HOLD = NOW.minusMinutes(1);

    @Autowired
    private BookingPlanRepository bookingPlanRepository;

    @Autowired
    private MaidRepository maidRepository;

    private Maid maid;

    @BeforeEach
    void setUp() {
        maid = maidRepository.save(newMaid("900000000001"));
    }

    @Test
    void findsVisitThatOverlapsTheSlot() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.CONFIRMED);

        assertThat(overlapExists(maid, MONDAY_10_AM.plusHours(1), MONDAY_12_PM.plusHours(1))).isTrue();
    }

    @Test
    void findsVisitWaitingForPayment() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isTrue();
    }

    @Test
    void ignoresVisitWaitingForPaymentWhenHoldHasExpired() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, EXPIRED_HOLD);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isFalse();
    }

    @Test
    void ignoresVisitWaitingForPaymentWhenHoldExpiresExactlyNow() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, NOW);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isFalse();
    }

    @Test
    void findsConfirmedVisitEvenWhenHoldHasExpired() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.CONFIRMED, EXPIRED_HOLD);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isTrue();
    }

    @Test
    void ignoresVisitThatEndsWhenTheSlotStarts() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.CONFIRMED);

        assertThat(overlapExists(maid, MONDAY_12_PM, MONDAY_12_PM.plusHours(1))).isFalse();
    }

    @Test
    void ignoresVisitThatStartsWhenTheSlotEnds() {
        saveVisit(maid, MONDAY_12_PM, MONDAY_12_PM.plusHours(1), BookingPlanStatus.CONFIRMED);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isFalse();
    }

    @Test
    void ignoresCancelledVisit() {
        saveCancelledVisit(maid, MONDAY_10_AM, MONDAY_12_PM);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isFalse();
    }

    @Test
    void ignoresVisitOfAnotherMaid() {
        Maid otherMaid = maidRepository.save(newMaid("900000000002"));
        saveVisit(otherMaid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.CONFIRMED);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isFalse();
    }

    @Test
    void expiresOnlyThePlanAndLeavesItsVisitsBooked() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, EXPIRED_HOLD);

        expireOverdueHolds();

        assertThat(planOfTestMaid().getStatus()).isEqualTo(BookingPlanStatus.EXPIRED);
        assertThat(planOfTestMaid().getVisits()).extracting(BookingVisit::getStatus).containsOnly(BookingVisitStatus.BOOKED);
    }

    @Test
    void expiresPendingPlanWhenHoldEndsExactlyNow() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, NOW);

        expireOverdueHolds();

        assertThat(planOfTestMaid().getStatus()).isEqualTo(BookingPlanStatus.EXPIRED);
    }

    @Test
    void keepsPendingPlanWhoseHoldIsStillLive() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, LIVE_HOLD);

        expireOverdueHolds();

        assertThat(planOfTestMaid().getStatus()).isEqualTo(BookingPlanStatus.HELD);
        assertThat(planOfTestMaid().getVisits()).extracting(BookingVisit::getStatus).containsOnly(BookingVisitStatus.BOOKED);
    }

    @Test
    void keepsConfirmedPlanEvenWhenItsHoldTimeHasPassed() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.CONFIRMED, EXPIRED_HOLD);

        expireOverdueHolds();

        assertThat(planOfTestMaid().getStatus()).isEqualTo(BookingPlanStatus.CONFIRMED);
        assertThat(planOfTestMaid().getVisits()).extracting(BookingVisit::getStatus).containsOnly(BookingVisitStatus.BOOKED);
    }

    @Test
    void expiredPlanNoLongerBlocksTheSlot() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, EXPIRED_HOLD);

        expireOverdueHolds();

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isFalse();
    }

    @Test
    void findsVisitWhosePaymentIsInProgressEvenWhenHoldHasExpired() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, EXPIRED_HOLD);
        planOfTestMaid().setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);

        assertThat(overlapExists(maid, MONDAY_10_AM, MONDAY_12_PM)).isTrue();
    }

    @Test
    void keepsPlanWhosePaymentIsInProgressEvenWhenHoldHasExpired() {
        saveVisit(maid, MONDAY_10_AM, MONDAY_12_PM, BookingPlanStatus.HELD, EXPIRED_HOLD);
        planOfTestMaid().setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);

        expireOverdueHolds();

        assertThat(planOfTestMaid().getStatus()).isEqualTo(BookingPlanStatus.PAYMENT_IN_PROGRESS);
        assertThat(planOfTestMaid().getVisits()).extracting(BookingVisit::getStatus).containsOnly(BookingVisitStatus.BOOKED);
    }

    private void expireOverdueHolds() {
        bookingPlanRepository.markBookingPlanExpired(NOW);
    }

    private BookingPlan planOfTestMaid() {
        return bookingPlanRepository.findAll().stream()
                .filter(plan -> plan.getMaidId().equals(maid.getId()))
                .findFirst()
                .orElseThrow();
    }

    private boolean overlapExists(Maid maid, LocalDateTime startTime, LocalDateTime endTime) {
        return bookingPlanRepository.countActiveVisitByMaidByTimeRange(maid.getId(), startTime, endTime, NOW) > 0;
    }

    private void saveVisit(Maid maid, LocalDateTime startTime, LocalDateTime endTime, BookingPlanStatus planStatus) {
        saveVisit(maid, startTime, endTime, planStatus, LIVE_HOLD);
    }

    private void saveCancelledVisit(Maid maid, LocalDateTime startTime, LocalDateTime endTime) {
        saveVisit(maid, startTime, endTime, BookingPlanStatus.CONFIRMED);
        planOfTestMaid().getVisits().get(0).setStatus(BookingVisitStatus.CANCELLED);
    }

    private void saveVisit(Maid maid, LocalDateTime startTime, LocalDateTime endTime, BookingPlanStatus planStatus, LocalDateTime holdExpiresAt) {
        BookingVisit visit = new BookingVisit();
        visit.setStartTime(startTime);
        visit.setEndTime(endTime);
        visit.setAmount(BigDecimal.valueOf(500));
        visit.setStatus(BookingVisitStatus.BOOKED);

        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setCustomerId("customer-1");
        bookingPlan.setMaidId(maid.getId());
        bookingPlan.setServiceType(ServiceType.CLEANING);
        bookingPlan.setBookingType(BookingType.SCHEDULED);
        bookingPlan.setStatus(planStatus);
        bookingPlan.setCronExpression("0 0 10 4 1 *");
        bookingPlan.setStartDate(startTime.toLocalDate());
        bookingPlan.setEndDate(startTime.toLocalDate());
        bookingPlan.setCreatedAt(NOW);
        bookingPlan.setHoldExpiresAt(holdExpiresAt);
        bookingPlan.setVisits(List.of(visit));
        bookingPlanRepository.save(bookingPlan);
    }

    private Maid newMaid(String governmentId) {
        Maid maid = new Maid();
        maid.setGovernmentId(governmentId);
        maid.setName("Test Maid");
        maid.setGender(Gender.FEMALE);
        maid.setLocality("Testville");
        maid.setPricePerHour(BigDecimal.valueOf(250));
        maid.setServiceTypes(Set.of(ServiceType.CLEANING));
        maid.setWorkingHours(List.of());
        return maid;
    }
}
