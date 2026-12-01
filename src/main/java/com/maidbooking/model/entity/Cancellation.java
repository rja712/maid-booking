package com.maidbooking.model.entity;

import com.maidbooking.model.enums.CancellationScope;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Cancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long planId;

    private Long bookingId;

    @Enumerated(EnumType.STRING)
    private CancellationScope scope;

    private BigDecimal refundAmount;

    private String reason;

    private LocalDateTime cancelledAt;
}
