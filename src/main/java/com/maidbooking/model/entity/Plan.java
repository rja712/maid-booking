package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.strategy.PlanDraft;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerId;

    private Long maidId;

    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;

    @Enumerated(EnumType.STRING)
    private BookingType bookingType;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;

    private String cronExpression;

    private LocalDate startDate;

    private LocalDate endDate;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "plan_id", nullable = false)
    private List<Booking> bookings;

    private LocalDateTime createdAt;

    public Plan(BookMaidRequest request, PlanDraft draft, BigDecimal pricePerHour) {
        this.customerId = request.customerId();
        this.maidId = request.maidId();
        this.serviceType = request.serviceType();
        this.bookingType = request.bookingType();
        this.status = BookingStatus.PENDING_PAYMENT;
        this.cronExpression = draft.cronExpression();
        this.startDate = draft.startDate();
        this.endDate = draft.endDate();
        this.bookings = draft.startTimes().stream().map(startTime -> new Booking(startTime, request.durationInMinutes(), pricePerHour)).toList();
        this.createdAt = LocalDateTime.now();
    }
}
