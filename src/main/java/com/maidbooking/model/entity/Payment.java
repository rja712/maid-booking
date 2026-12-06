package com.maidbooking.model.entity;

import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.PaymentType;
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
    private PaymentType type;

    private String idempotencyKey;

    private String gatewayReference;

    private LocalDateTime createdAt;

    public Payment(BookingPlan bookingPlan, PaymentMethod method, String idempotencyKey) {
        this.bookingPlanId = bookingPlan.getId();
        this.method = method;
        this.amount = bookingPlan.getTotalAmount();
        this.status = PaymentStatus.PENDING;
        this.type = PaymentType.BOOKING;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = LocalDateTime.now();
    }

    public Payment(Payment bookingPayment, BigDecimal refundAmount) {
        this.bookingPlanId = bookingPayment.getBookingPlanId();
        this.method = bookingPayment.getMethod();
        this.amount = refundAmount;
        this.status = PaymentStatus.PENDING;
        this.type = PaymentType.REFUND;
        this.idempotencyKey = "refund-" + UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
    }
}
