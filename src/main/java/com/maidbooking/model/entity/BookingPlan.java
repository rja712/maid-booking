package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class BookingPlan {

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
    private BookingPlanStatus status;

    private String cronExpression;

    private LocalDate startDate;

    private LocalDate endDate;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "booking_plan_id", nullable = false)
    private List<BookingVisit> visits;

    private LocalDateTime createdAt;

    private LocalDateTime holdExpiresAt;

    public BookingPlan(BookMaidRequest request, String cronExpression, LocalDate startDate, LocalDate endDate, List<BookingVisit> visits, Duration holdTtl) {
        this.customerId = request.customerId();
        this.maidId = request.maidId();
        this.serviceType = request.serviceType();
        this.bookingType = request.bookingType();
        this.status = BookingPlanStatus.PENDING;
        this.cronExpression = cronExpression;
        this.startDate = startDate;
        this.endDate = endDate;
        this.visits = visits;
        this.createdAt = LocalDateTime.now();
        this.holdExpiresAt = createdAt.plus(holdTtl);
    }

    public boolean isHoldExpired(LocalDateTime now) {
        return !holdExpiresAt.isAfter(now);
    }

    public BigDecimal getTotalAmount() {
        return visits.stream()
                .map(BookingVisit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void markPaid(Long paymentId) {
        this.status = BookingPlanStatus.CONFIRMED;
        for (BookingVisit visit : visits) {
            visit.setStatus(BookingVisitStatus.CONFIRMED);
            visit.setPaymentId(paymentId);
        }
    }
}
