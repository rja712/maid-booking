package com.maidbooking.repository;

import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByStatus(RefundStatus status);

    Optional<Refund> findByPaymentId(Long paymentId);

    @Modifying
    @Query("UPDATE Refund refund SET refund.status = :newStatus WHERE refund.id = :refundId AND refund.status = :currentStatus")
    int updateStatusIfCurrent(@Param("refundId") Long refundId,
                              @Param("currentStatus") RefundStatus currentStatus,
                              @Param("newStatus") RefundStatus newStatus);
}
