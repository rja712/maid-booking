package com.maidbooking.model.entity;

import com.maidbooking.model.enums.PaymentDirection;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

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

    @Enumerated(EnumType.STRING)
    private PaymentDirection direction;

    private String idempotencyKey;

    private String gatewayReference;

    private LocalDateTime createdAt;

    public Payment(BookingPlan bookingPlan, PaymentMethod method, String idempotencyKey) {
        this.bookingPlanId = bookingPlan.getId();
        this.method = method;
        this.amount = bookingPlan.getTotalAmount();
        this.status = PaymentStatus.PENDING;
        this.direction = PaymentDirection.INBOUND;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = LocalDateTime.now();
    }

    public Payment(Payment inboundPayment, BigDecimal refundAmount) {
        this.bookingPlanId = inboundPayment.getBookingPlanId();
        this.method = inboundPayment.getMethod();
        this.amount = refundAmount;
        this.status = PaymentStatus.PENDING;
        this.direction = PaymentDirection.OUTBOUND;
        this.idempotencyKey = "refund-" + UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
    }
}
