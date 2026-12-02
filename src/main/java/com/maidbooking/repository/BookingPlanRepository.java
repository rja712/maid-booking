package com.maidbooking.repository;

import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingPlanRepository extends JpaRepository<BookingPlan, Long> {

    @Query("""
            SELECT COUNT(visit) > 0
            FROM BookingPlan plan
            JOIN bookingPlan.visits visit
            WHERE plan.maidId = :maidId
              AND visit.status IN :statuses
              AND visit.startTime < :endTime
              AND visit.endTime > :startTime
            """)
    boolean existsOverlappingVisit(@Param("maidId") Long maidId, @Param("statuses") List<BookingStatus> statuses, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
}
