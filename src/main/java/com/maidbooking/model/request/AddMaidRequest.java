package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record AddMaidRequest(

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
        List<@Valid @NotNull(message = "workingHours must not contain empty entries") WorkingHoursRequest> workingHours) {

    @AssertTrue(message = "working hours must not overlap on any day")
    public boolean isWorkingHoursWithoutOverlap() {
        if (workingHours == null) {
            return true;
        }

        boolean hasInvalidHours = workingHours.stream().anyMatch(hours -> hours == null || hours.isInvalid());
        if (hasInvalidHours) {
            return true;
        }

        boolean hasOverlapHours = workingHours.stream().noneMatch(hours -> hours.overlapsAnyOf(workingHours));
        return hasOverlapHours;
    }
}
