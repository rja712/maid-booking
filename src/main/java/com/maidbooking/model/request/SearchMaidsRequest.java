package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SearchMaidsRequest(

        @NotBlank(message = "locality is required")
        String locality,

        @NotNull(message = "serviceType is required")
        ServiceType serviceType,

        LocalDate date,

        LocalDateTime startTime,

        LocalDateTime endTime,

        @DecimalMin(value = "0.0", message = "minRating must be between 0 and 5")
        @DecimalMax(value = "5.0", message = "minRating must be between 0 and 5")
        Double minRating,

        @Positive(message = "maxPricePerHour must be greater than 0")
        BigDecimal maxPricePerHour,

        Gender gender) {

    @AssertTrue(message = "give either date or a time range, not both")
    public boolean isEitherDateOrTimeRange() {
        return date == null || (startTime == null && endTime == null);
    }

    @AssertTrue(message = "startTime and endTime must be given together")
    public boolean isTimeRangeComplete() {
        return (startTime == null) == (endTime == null);
    }

    @AssertTrue(message = "endTime must be after startTime")
    public boolean isEndAfterStart() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }

    @AssertTrue(message = "startTime and endTime must be on the same day")
    public boolean isOnSameDay() {
        return startTime == null || endTime == null || startTime.toLocalDate().equals(endTime.toLocalDate());
    }
}
