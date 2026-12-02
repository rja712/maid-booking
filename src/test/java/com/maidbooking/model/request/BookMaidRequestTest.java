package com.maidbooking.model.request;

import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookMaidRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static final LocalDateTime FUTURE_START = LocalDateTime.now().plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
    private static final LocalDate FUTURE_END_DATE = FUTURE_START.toLocalDate().plusDays(14);
    private static final String WEEKDAYS_AT_10_AM = "0 0 10 * * MON-FRI";

    @Test
    void instantRequestWithoutStartTimeIsValid() {
        BookMaidRequest request = request(BookingType.INSTANT, null, 60, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void scheduledRequestWithFutureStartTimeIsValid() {
        BookMaidRequest request = request(BookingType.SCHEDULED, FUTURE_START, 60, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void recurringRequestWithCronAndEndDateIsValid() {
        BookMaidRequest request = request(BookingType.RECURRING, FUTURE_START, 60, WEEKDAYS_AT_10_AM, FUTURE_END_DATE);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void customerIdIsRequired() {
        BookMaidRequest request = new BookMaidRequest(" ", 1L, ServiceType.CLEANING, BookingType.INSTANT, null, 60, null, null);

        assertThat(errorsOf(request)).containsExactly("customerId is required");
    }

    @Test
    void maidIdIsRequired() {
        BookMaidRequest request = new BookMaidRequest("customer-1", null, ServiceType.CLEANING, BookingType.INSTANT, null, 60, null, null);

        assertThat(errorsOf(request)).containsExactly("maidId is required");
    }

    @Test
    void serviceTypeIsRequired() {
        BookMaidRequest request = new BookMaidRequest("customer-1", 1L, null, BookingType.INSTANT, null, 60, null, null);

        assertThat(errorsOf(request)).containsExactly("serviceType is required");
    }

    @Test
    void bookingTypeIsRequired() {
        BookMaidRequest request = request(null, null, 60, null, null);

        assertThat(errorsOf(request)).containsExactly("bookingType is required");
    }

    @Test
    void durationMustBePositive() {
        BookMaidRequest request = request(BookingType.INSTANT, null, 0, null, null);

        assertThat(errorsOf(request)).containsExactly("durationInMinutes must be greater than 0");
    }

    @Test
    void startTimeInThePastIsRejected() {
        BookMaidRequest request = request(BookingType.SCHEDULED, LocalDateTime.now().minusDays(1), 60, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime must be in the future");
    }

    @Test
    void scheduledRequestWithoutStartTimeIsRejected() {
        BookMaidRequest request = request(BookingType.SCHEDULED, null, 60, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime is required for SCHEDULED and RECURRING bookings, and not allowed for INSTANT bookings");
    }

    @Test
    void instantRequestWithStartTimeIsRejected() {
        BookMaidRequest request = request(BookingType.INSTANT, FUTURE_START, 60, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime is required for SCHEDULED and RECURRING bookings, and not allowed for INSTANT bookings");
    }

    @Test
    void recurringRequestWithoutCronIsRejected() {
        BookMaidRequest request = request(BookingType.RECURRING, FUTURE_START, 60, null, FUTURE_END_DATE);

        assertThat(errorsOf(request)).containsExactly("cronExpression and endDate are required for RECURRING bookings");
    }

    @Test
    void recurringRequestWithoutEndDateIsRejected() {
        BookMaidRequest request = request(BookingType.RECURRING, FUTURE_START, 60, WEEKDAYS_AT_10_AM, null);

        assertThat(errorsOf(request)).containsExactly("cronExpression and endDate are required for RECURRING bookings");
    }

    @Test
    void scheduledRequestWithCronIsRejected() {
        BookMaidRequest request = request(BookingType.SCHEDULED, FUTURE_START, 60, WEEKDAYS_AT_10_AM, null);

        assertThat(errorsOf(request)).containsExactly("cronExpression and endDate are allowed only for RECURRING bookings");
    }

    @Test
    void invalidCronIsRejected() {
        BookMaidRequest request = request(BookingType.RECURRING, FUTURE_START, 60, "every monday", FUTURE_END_DATE);

        assertThat(errorsOf(request)).containsExactly("cronExpression must be a valid 6 field cron, like 0 0 9 * * MON-FRI");
    }

    @Test
    void endDateBeforeStartDateIsRejected() {
        BookMaidRequest request = request(BookingType.RECURRING, FUTURE_START, 60, WEEKDAYS_AT_10_AM, FUTURE_START.toLocalDate().minusDays(1));

        assertThat(errorsOf(request)).containsExactly("endDate must not be before the date of startTime");
    }

    @Test
    void endDateOnStartDateIsValid() {
        BookMaidRequest request = request(BookingType.RECURRING, FUTURE_START, 60, WEEKDAYS_AT_10_AM, FUTURE_START.toLocalDate());

        assertThat(errorsOf(request)).isEmpty();
    }

    private BookMaidRequest request(BookingType bookingType, LocalDateTime startTime, int durationInMinutes, String cronExpression, LocalDate endDate) {
        return new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, bookingType, startTime, durationInMinutes, cronExpression, endDate);
    }

    private List<String> errorsOf(BookMaidRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
