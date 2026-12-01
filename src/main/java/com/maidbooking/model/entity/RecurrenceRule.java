package com.maidbooking.model.entity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record RecurrenceRule(Set<DayOfWeek> daysOfWeek, LocalTime timeOfDay, LocalDate startDate, LocalDate endDate) {
}
