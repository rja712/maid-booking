package com.maidbooking.model.entity;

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
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bookingPlanId;

    private Long bookingVisitId;

    private Long paymentId;

    private BigDecimal amount;

    private LocalDateTime createdAt;

    public Refund(BookingPlan bookingPlan, BookingVisit bookingVisit, BigDecimal amount) {
        this.bookingPlanId = bookingPlan.getId();
        this.bookingVisitId = bookingVisit.getId();
        this.amount = amount;
        this.createdAt = LocalDateTime.now();
    }
}
