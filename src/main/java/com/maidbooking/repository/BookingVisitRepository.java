package com.maidbooking.repository;

import com.maidbooking.model.entity.BookingVisit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingVisitRepository extends JpaRepository<BookingVisit, Long> {
}
