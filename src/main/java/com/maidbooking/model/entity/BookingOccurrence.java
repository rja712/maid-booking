package com.maidbooking.model.entity;

import com.maidbooking.model.enums.BookingStatus;
import jakarta.persistence.Column;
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
public class BookingOccurrence {

    @Id
    private String id;

    @Column(name = "booking_id", insertable = false, updatable = false)
    private String bookingId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private BookingStatus status;
}
