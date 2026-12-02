package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class BookingVisit {

    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_plan_id", insertable = false, updatable = false)
    private Long bookingPlanId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    public BookingVisit(LocalDateTime startTime, int durationInMinutes, BigDecimal pricePerHour) {
        this.startTime = startTime;
        this.endTime = startTime.plusMinutes(durationInMinutes);
        this.amount = pricePerHour.multiply(BigDecimal.valueOf(durationInMinutes)).divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
        this.status = BookingStatus.PENDING_PAYMENT;
    }
}
