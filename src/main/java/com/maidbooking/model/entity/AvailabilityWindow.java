package com.maidbooking.model.entity;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record AvailabilityWindow(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
}
