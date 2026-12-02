package com.maidbooking.model.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record WorkingHoursRequest(

        @NotNull(message = "dayOfWeek is required")
        DayOfWeek dayOfWeek,

        @NotNull(message = "startTime is required")
        LocalTime startTime,

        @NotNull(message = "endTime is required")
        LocalTime endTime) {

    @AssertTrue(message = "endTime must be after startTime")
    public boolean isEndAfterStart() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }

    public boolean isInvalid() {
        boolean hasMissingField = dayOfWeek == null || startTime == null || endTime == null;
        if (hasMissingField) {
            return true;
        }
        return endTime.isBefore(startTime) || endTime.equals(startTime);
    }

    public boolean overlapsAnyOf(List<WorkingHoursRequest> allHours) {
        return allHours.stream()
                .anyMatch(otherHours -> {

                    boolean isDifferentEntry = otherHours != this;
                    boolean isSameDay = dayOfWeek == otherHours.dayOfWeek;
                    boolean startsBeforeOtherEnds = startTime.isBefore(otherHours.endTime);
                    boolean endsAfterOtherStarts = endTime.isAfter(otherHours.startTime);

                    return isDifferentEntry && isSameDay && startsBeforeOtherEnds && endsAfterOtherStarts;
                });
    }
}
