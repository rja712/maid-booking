package com.maidbooking.model.request;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookMaidRequest(

        @NotBlank(message = "customerId is required")
        @Schema(example = "customer-1")
        String customerId,

        @NotNull(message = "maidId is required")
        @Schema(example = "6")
        Long maidId,

        @NotNull(message = "serviceType is required")
        @Schema(example = "CLEANING")
        ServiceType serviceType,

        @NotNull(message = "bookingType is required")
        @Schema(description = "INSTANT starts now; SCHEDULED is one visit; RECURRING repeats by cron till endDate", example = "RECURRING")
        BookingType bookingType,

        @Future(message = "startTime must be in the future")
        @Schema(description = "Not allowed for INSTANT. Must be at least 15 minutes from now", example = "2026-12-21T10:00")
        LocalDateTime startTime,

        @Positive(message = "durationInMinutes must be greater than 0")
        @Schema(example = "60")
        int durationInMinutes,

        @Schema(description = "6 field cron, RECURRING only", example = "\"0 0 10 * * MON-FRI\"")
        String cronExpression,

        @Schema(description = "Last day of a RECURRING plan", example = "2026-12-25")
        LocalDate endDate) {

    @Schema(hidden = true)
    @AssertTrue(message = "startTime is required for SCHEDULED and RECURRING bookings, and not allowed for INSTANT bookings")
    public boolean isStartTimeGivenOnlyWhenNeeded() {
        return bookingType == null || (bookingType == BookingType.INSTANT) == (startTime == null);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "cronExpression and endDate are required for RECURRING bookings")
    public boolean isRecurringDetailsGivenForRecurring() {
        return bookingType != BookingType.RECURRING || (cronExpression != null && endDate != null);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "cronExpression and endDate are allowed only for RECURRING bookings")
    public boolean isRecurringDetailsAbsentOtherwise() {
        return bookingType == BookingType.RECURRING || (cronExpression == null && endDate == null);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "cronExpression must be a valid 6 field cron, like 0 0 9 * * MON-FRI")
    public boolean isCronExpressionValid() {
        return cronExpression == null || CronExpression.isValidExpression(cronExpression);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "endDate must not be before the date of startTime")
    public boolean isEndDateNotBeforeStartDate() {

        if (startTime == null || endDate == null) {
            return true;
        }

        LocalDate startDate = startTime.toLocalDate();

        return endDate.isAfter(startDate) || endDate.isEqual(startDate);
    }
}
