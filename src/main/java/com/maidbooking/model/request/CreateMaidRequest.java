package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record CreateMaidRequest(

        @NotBlank(message = "name is required")
        String name,

        @NotBlank(message = "governmentId is required")
        @Pattern(regexp = "\\d{12}", message = "governmentId must be a 12 digit Aadhaar number")
        String governmentId,

        @NotNull(message = "gender is required")
        Gender gender,

        @NotBlank(message = "locality is required")
        String locality,

        @NotEmpty(message = "serviceTypes is required")
        Set<ServiceType> serviceTypes,

        @NotNull(message = "pricePerHour is required")
        @Positive(message = "pricePerHour must be greater than 0")
        BigDecimal pricePerHour,

        @NotEmpty(message = "workingHours is required")
        List<@Valid @NotNull(message = "workingHours must not contain empty entries") WorkingHours> workingHours) {

    @AssertTrue(message = "working hours must not overlap on any day")
    public boolean isWorkingHoursWithoutOverlap() {
        if (workingHours == null) {
            return true;
        }

        boolean hasInvalidHours = workingHours.stream().anyMatch(hours -> hours == null || hours.isInvalid());
        if (hasInvalidHours) {
            return true;
        }

        boolean isWithoutOverlap = workingHours.stream().noneMatch(hours -> hours.hasOverlapWithAnother(workingHours));
        return isWithoutOverlap;
    }

    public record WorkingHours(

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

        public boolean hasOverlapWithAnother(List<WorkingHours> allHours) {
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
}
