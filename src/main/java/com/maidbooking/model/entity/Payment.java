package com.maidbooking.model.entity;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bookingPlanId;

    @Enumerated(EnumType.STRING)
    private PaymentMethod method;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String idempotencyKey;

    private String gatewayReference;

    private LocalDateTime createdAt;

    public Payment(BookingPlan bookingPlan, PaymentMethod method, String idempotencyKey, String gatewayReference) {
        this.bookingPlanId = bookingPlan.getId();
        this.method = method;
        this.amount = bookingPlan.getTotalAmount();
        this.status = PaymentStatus.SUCCESS;
        this.idempotencyKey = idempotencyKey;
        this.gatewayReference = gatewayReference;
        this.createdAt = LocalDateTime.now();
    }
}
