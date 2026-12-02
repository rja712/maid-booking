package com.maidbooking.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "booking.recurring")
public record RecurringBookingProperties(

        @DefaultValue("100")
        @Positive(message = "booking.recurring.max-bookings must be greater than 0")
        int maxBookings) {
}
