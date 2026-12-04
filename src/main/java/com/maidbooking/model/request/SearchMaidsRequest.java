package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record SearchMaidsRequest(

        @Schema(description = "Maids in any of these localities. Empty means all localities")
        List<String> localities,

        @Schema(description = "Maids who offer any of these services. Empty means all services")
        List<ServiceType> serviceTypes,

        @NotNull(message = "date is required")
        @Schema(description = "Only maids who work on this day", example = "2026-12-14")
        LocalDate date,

        @Schema(type = "string", description = "With endTime, only maids who work and are free in this time", example = "10:00")
        LocalTime startTime,

        @Schema(type = "string", example = "12:00")
        LocalTime endTime,

        @DecimalMin(value = "0.0", message = "minRating must be between 0 and 5")
        @DecimalMax(value = "5.0", message = "minRating must be between 0 and 5")
        @Schema(example = "4.5")
        Double minRating,

        @Positive(message = "maxPricePerHour must be greater than 0")
        @Schema(example = "250")
        BigDecimal maxPricePerHour,

        @Schema(example = "FEMALE")
        Gender gender) {

    @Schema(hidden = true)
    @AssertTrue(message = "startTime and endTime must be given together")
    public boolean isTimeRangeComplete() {
        return (startTime == null) == (endTime == null);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "endTime must be after startTime")
    public boolean isEndAfterStart() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
