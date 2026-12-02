package com.maidbooking.repository;

import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PlanRepository extends JpaRepository<Plan, Long> {

    @Query("""
            SELECT COUNT(booking) > 0
            FROM Plan plan
            JOIN plan.bookings booking
            WHERE plan.maidId = :maidId
              AND booking.status IN :statuses
              AND booking.startTime < :endTime
              AND booking.endTime > :startTime
            """)
    boolean existsOverlappingBooking(@Param("maidId") Long maidId,
                                     @Param("statuses") List<BookingStatus> statuses,
                                     @Param("startTime") LocalDateTime startTime,
                                     @Param("endTime") LocalDateTime endTime);
}
