package com.maidbooking.repository;

import com.maidbooking.model.entity.BookingPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface BookingPlanRepository extends JpaRepository<BookingPlan, Long> {

    @Query("""
            SELECT COUNT(visit)
            FROM BookingPlan plan
            JOIN plan.visits visit
            WHERE plan.maidId = :maidId
              AND (visit.status = com.maidbooking.model.enums.BookingStatus.CONFIRMED
                   OR (visit.status = com.maidbooking.model.enums.BookingStatus.PENDING AND plan.holdExpiresAt > :now))
              AND visit.startTime < :endTime
              AND visit.endTime > :startTime
            """)
    long countVisitsByMaidIdOverlappingTimeRange(@Param("maidId") Long maidId,
                                                 @Param("startTime") LocalDateTime startTime,
                                                 @Param("endTime") LocalDateTime endTime,
                                                 @Param("now") LocalDateTime now);
}
