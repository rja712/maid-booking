package com.maidbooking.model.request;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.constraints.*;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookMaidRequest(

        @NotBlank(message = "customerId is required")
        String customerId,

        @NotNull(message = "maidId is required")
        Long maidId,

        @NotNull(message = "serviceType is required")
        ServiceType serviceType,

        @NotNull(message = "bookingType is required")
        BookingType bookingType,

        @Future(message = "startTime must be in the future")
        LocalDateTime startTime,

        @Positive(message = "durationInMinutes must be greater than 0")
        int durationInMinutes,

        String cronExpression,

        LocalDate endDate) {

    @AssertTrue(message = "startTime is required for SCHEDULED and RECURRING bookings, and not allowed for INSTANT bookings")
    public boolean isStartTimeGivenOnlyWhenNeeded() {
        return bookingType == null || (bookingType == BookingType.INSTANT) == (startTime == null);
    }

    @AssertTrue(message = "cronExpression and endDate are required for RECURRING bookings")
    public boolean isRecurringDetailsGivenForRecurring() {
        return bookingType != BookingType.RECURRING || (cronExpression != null && endDate != null);
    }

    @AssertTrue(message = "cronExpression and endDate are allowed only for RECURRING bookings")
    public boolean isRecurringDetailsAbsentOtherwise() {
        return bookingType == BookingType.RECURRING || (cronExpression == null && endDate == null);
    }

    @AssertTrue(message = "cronExpression must be a valid 6 field cron, like 0 0 9 * * MON-FRI")
    public boolean isCronExpressionValid() {
        return cronExpression == null || CronExpression.isValidExpression(cronExpression);
    }

    @AssertTrue(message = "endDate must not be before the date of startTime")
    public boolean isEndDateNotBeforeStartDate() {

        if (startTime == null || endDate == null) {
            return true;
        }

        LocalDate startDate = startTime.toLocalDate();

        return endDate.isAfter(startDate) || endDate.isEqual(startDate);
    }
}
