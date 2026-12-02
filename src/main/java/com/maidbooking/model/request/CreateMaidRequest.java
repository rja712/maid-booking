package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record CreateMaidRequest(

        @NotBlank(message = "name is required")
        @Schema(example = "Farah")
        String name,

        @NotBlank(message = "governmentId is required")
        @Pattern(regexp = "\\d{12}", message = "governmentId must be a 12 digit Aadhaar number")
        @Schema(description = "12 digit Aadhaar number", example = "123456789012")
        String governmentId,

        @NotNull(message = "gender is required")
        @Schema(example = "FEMALE")
        Gender gender,

        @NotBlank(message = "locality is required")
        @Schema(example = "Whitefield")
        String locality,

        @NotEmpty(message = "serviceTypes is required")
        Set<ServiceType> serviceTypes,

        @NotNull(message = "pricePerHour is required")
        @Positive(message = "pricePerHour must be greater than 0")
        @Schema(example = "300")
        BigDecimal pricePerHour,

        @NotEmpty(message = "workingHours is required")
        List<@Valid @NotNull(message = "workingHours must not contain empty entries") WorkingHours> workingHours) {

    @Schema(hidden = true)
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
            @Schema(example = "MONDAY")
            DayOfWeek dayOfWeek,

            @NotNull(message = "startTime is required")
            @Schema(example = "09:00")
            LocalTime startTime,

            @NotNull(message = "endTime is required")
            @Schema(example = "17:00")
            LocalTime endTime) {

        @Schema(hidden = true)
        @AssertTrue(message = "endTime must be after startTime")
        public boolean isEndAfterStart() {
            return startTime == null || endTime == null || endTime.isAfter(startTime);
        }

        @Schema(hidden = true)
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
