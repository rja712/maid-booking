package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SearchMaidsRequest(

        @NotBlank(message = "locality is required")
        @Schema(example = "Koramangala")
        String locality,

        @NotNull(message = "serviceType is required")
        @Schema(example = "CLEANING")
        ServiceType serviceType,

        @Schema(description = "Only maids who work on this day. Do not send with startTime and endTime", example = "2026-12-14")
        LocalDate date,

        @Schema(description = "Only maids who are free from startTime to endTime, same day", example = "2026-12-14T10:00")
        LocalDateTime startTime,

        @Schema(example = "2026-12-14T12:00")
        LocalDateTime endTime,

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
    @AssertTrue(message = "give either date or a time range, not both")
    public boolean isEitherDateOrTimeRange() {
        return date == null || (startTime == null && endTime == null);
    }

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

    @Schema(hidden = true)
    @AssertTrue(message = "startTime and endTime must be on the same day")
    public boolean isOnSameDay() {
        return startTime == null || endTime == null || startTime.toLocalDate().equals(endTime.toLocalDate());
    }
}
