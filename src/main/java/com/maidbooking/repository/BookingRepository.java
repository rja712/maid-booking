package com.maidbooking.repository;

import com.maidbooking.model.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, String> {

    @Query("""
            SELECT DISTINCT plan.maidId
            FROM Plan plan
            JOIN plan.bookings booking
            WHERE plan.maidId IN :maidIds
              AND booking.status <> com.maidbooking.model.enums.BookingStatus.CANCELLED
              AND booking.startTime < :endTime
              AND booking.endTime > :startTime
            """)
    List<String> findBookedMaidIds(@Param("maidIds") List<String> maidIds,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime);
}
