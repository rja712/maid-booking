package com.maidbooking.repository;

import com.maidbooking.model.entity.BookingPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface BookingPlanRepository extends JpaRepository<BookingPlan, Long> {

    Optional<BookingPlan> findByVisitsId(Long bookingVisitId);

    @Query("""
            SELECT COUNT(visit)
            FROM BookingPlan plan
            JOIN plan.visits visit
            WHERE plan.maidId = :maidId
              AND visit.status = com.maidbooking.model.enums.BookingVisitStatus.BOOKED
              AND (plan.status IN (com.maidbooking.model.enums.BookingPlanStatus.CONFIRMED, com.maidbooking.model.enums.BookingPlanStatus.PAYMENT_IN_PROGRESS)
                   OR (plan.status = com.maidbooking.model.enums.BookingPlanStatus.RESERVED AND plan.holdExpiresAt > :now))
              AND visit.startTime < :endTime
              AND visit.endTime > :startTime
            """)
    long countActiveVisitByMaidByTimeRange(@Param("maidId") Long maidId,
                                           @Param("startTime") LocalDateTime startTime,
                                           @Param("endTime") LocalDateTime endTime,
                                           @Param("now") LocalDateTime now);
}
