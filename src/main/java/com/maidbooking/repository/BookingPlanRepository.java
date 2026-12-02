package com.maidbooking.repository;

import com.maidbooking.model.entity.BookingPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface BookingPlanRepository extends JpaRepository<BookingPlan, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE BookingPlan plan
            SET plan.status = com.maidbooking.model.enums.BookingPlanStatus.EXPIRED
            WHERE plan.status = com.maidbooking.model.enums.BookingPlanStatus.PENDING
              AND plan.holdExpiresAt <= :now
            """)
    void markBookingPlanExpired(@Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE BookingVisit visit
            SET visit.status = com.maidbooking.model.enums.BookingVisitStatus.EXPIRED
            WHERE visit.status = com.maidbooking.model.enums.BookingVisitStatus.PENDING
              AND visit.bookingPlanId IN (
                  SELECT plan.id
                  FROM BookingPlan plan
                  WHERE plan.status = com.maidbooking.model.enums.BookingPlanStatus.EXPIRED)
            """)
    void markBookingVisitExpired();

    @Query("""
            SELECT COUNT(visit)
            FROM BookingPlan plan
            JOIN plan.visits visit
            WHERE plan.maidId = :maidId
              AND (visit.status = com.maidbooking.model.enums.BookingVisitStatus.CONFIRMED
                   OR (visit.status = com.maidbooking.model.enums.BookingVisitStatus.PENDING AND plan.holdExpiresAt > :now))
              AND visit.startTime < :endTime
              AND visit.endTime > :startTime
            """)
    long countBookingVisitByAvailableMaidByTimeRange(@Param("maidId") Long maidId,
                                                     @Param("startTime") LocalDateTime startTime,
                                                     @Param("endTime") LocalDateTime endTime,
                                                     @Param("now") LocalDateTime now);
}
