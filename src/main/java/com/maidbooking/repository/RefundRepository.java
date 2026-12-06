package com.maidbooking.repository;

import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    Optional<Refund> findByPaymentId(Long paymentId);

    @Modifying
    @Query("UPDATE Refund refund SET refund.status = :newStatus WHERE refund.id = :refundId AND refund.status = :currentStatus")
    int updateStatusIfCurrent(@Param("refundId") Long refundId,
                              @Param("currentStatus") RefundStatus currentStatus,
                              @Param("newStatus") RefundStatus newStatus);

    @Query("SELECT refund FROM Refund refund WHERE refund.status = :status AND (refund.queuedAt IS NULL OR refund.queuedAt < :queuedBefore)")
    List<Refund> findReadyToQueue(@Param("status") RefundStatus status,
                                  @Param("queuedBefore") LocalDateTime queuedBefore);

    @Modifying
    @Query("UPDATE Refund refund SET refund.queuedAt = :queuedAt WHERE refund.id = :refundId")
    int markQueued(@Param("refundId") Long refundId,
                   @Param("queuedAt") LocalDateTime queuedAt);
}
