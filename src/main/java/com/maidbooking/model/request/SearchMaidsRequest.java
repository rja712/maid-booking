package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SearchMaidsRequest(
        @NotBlank(message = "locality is required") String locality,
        @NotNull(message = "serviceType is required") ServiceType serviceType,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Double minRating,
        BigDecimal maxPricePerHour,
        Gender gender) {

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
