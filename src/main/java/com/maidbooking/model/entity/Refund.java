package com.maidbooking.model.entity;

import com.maidbooking.model.enums.RefundStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "refund_visit", joinColumns = @JoinColumn(name = "refund_id"))
    @Column(name = "booking_visit_id")
    private List<Long> bookingVisitIds = new ArrayList<>();

    private Long paymentId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private RefundStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime queuedAt;

    public Refund(BookingPlan bookingPlan, List<BookingVisit> bookingVisits, BigDecimal amount) {
        this.bookingPlanId = bookingPlan.getId();
        this.bookingVisitIds = new ArrayList<>(bookingVisits.stream().map(BookingVisit::getId).toList());
        this.amount = amount;
        this.status = RefundStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }
}
