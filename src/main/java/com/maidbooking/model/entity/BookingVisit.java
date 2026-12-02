package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingVisitStatus;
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
public class BookingVisit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_plan_id", insertable = false, updatable = false)
    private Long bookingPlanId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private BookingVisitStatus status;

    private Long paymentId;

    public BookingVisit(LocalDateTime startTime, int durationInMinutes, BigDecimal amount) {
        this.startTime = startTime;
        this.endTime = startTime.plusMinutes(durationInMinutes);
        this.amount = amount;
        this.status = BookingVisitStatus.PENDING;
    }
}
