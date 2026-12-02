package com.maidbooking.repository;

import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByStatus(RefundStatus status);

    Optional<Refund> findByPaymentId(Long paymentId);
}
