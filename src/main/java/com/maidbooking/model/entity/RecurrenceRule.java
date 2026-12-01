package com.maidbooking.model.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RecurrenceRule {

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "booking_recurrence_day", joinColumns = @JoinColumn(name = "booking_id"))
    @Column(name = "day_of_week")
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> daysOfWeek;

    @Column(name = "recurrence_time_of_day")
    private LocalTime timeOfDay;

    @Column(name = "recurrence_start_date")
    private LocalDate startDate;

    @Column(name = "recurrence_end_date")
    private LocalDate endDate;
}
