package com.maidbooking.model.entity;

import com.maidbooking.model.enums.CancellationScope;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
    private String id;

    private String bookingId;

    private String occurrenceId;

    @Enumerated(EnumType.STRING)
    private CancellationScope scope;

    private BigDecimal refundAmount;

    private String reason;

    private LocalDateTime cancelledAt;
}
