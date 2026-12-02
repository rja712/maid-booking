package com.maidbooking.repository;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.PaymentDirection;
import com.maidbooking.model.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByBookingPlanIdAndDirectionAndStatus(Long bookingPlanId, PaymentDirection direction, PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findWithLockById(Long id);

    List<Payment> findByStatusAndCreatedAtBefore(PaymentStatus status, LocalDateTime createdBefore);
}
