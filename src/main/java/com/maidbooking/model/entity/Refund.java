package com.maidbooking.model.entity;

import com.maidbooking.model.enums.RefundStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bookingPlanId;

    private Long bookingVisitId;

    private Long paymentId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private RefundStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime queuedAt;

    public Refund(BookingPlan bookingPlan, BookingVisit bookingVisit, BigDecimal amount) {
        this.bookingPlanId = bookingPlan.getId();
        this.bookingVisitId = bookingVisit.getId();
        this.amount = amount;
        this.status = RefundStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }
}
