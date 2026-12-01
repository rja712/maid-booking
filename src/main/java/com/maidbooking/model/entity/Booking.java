package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", insertable = false, updatable = false)
    private Long planId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;
}
