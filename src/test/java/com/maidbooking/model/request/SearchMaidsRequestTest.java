package com.maidbooking.model.request;

import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchMaidsRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final LocalDateTime MONDAY_12_PM = LocalDateTime.of(2026, 12, 7, 12, 0);
    private static final LocalDateTime TUESDAY_12_PM = LocalDateTime.of(2026, 12, 8, 12, 0);

    @Test
    void requestWithLocalityAndServiceTypeIsValid() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void requestWithValidTimeRangeIsValid() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, MONDAY_10_AM, MONDAY_12_PM, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void requestWithDateAloneIsValid() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, MONDAY, null, null, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void dateTogetherWithTimeRangeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, MONDAY, MONDAY_10_AM, MONDAY_12_PM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("give either date or a time range, not both");
    }

    @Test
    void localityIsRequired() {
        SearchMaidsRequest request = new SearchMaidsRequest(null, ServiceType.CLEANING, null, null, null, null, null, null);

        assertThat(errorsOf(request)).containsExactly("locality is required");
    }

    @Test
    void blankLocalityIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("  ", ServiceType.CLEANING, null, null, null, null, null, null);

        assertThat(errorsOf(request)).containsExactly("locality is required");
    }

    @Test
    void serviceTypeIsRequired() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", null, null, null, null, null, null, null);

        assertThat(errorsOf(request)).containsExactly("serviceType is required");
    }

    @Test
    void startTimeWithoutEndTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, MONDAY_10_AM, null, null, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime and endTime must be given together");
    }

    @Test
    void endTimeWithoutStartTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, MONDAY_12_PM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime and endTime must be given together");
    }

    @Test
    void endTimeBeforeStartTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, MONDAY_12_PM, MONDAY_10_AM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("endTime must be after startTime");
    }

    @Test
    void endTimeEqualToStartTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, MONDAY_10_AM, MONDAY_10_AM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("endTime must be after startTime");
    }

    @Test
    void timeRangeAcrossTwoDaysIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, MONDAY_10_AM, TUESDAY_12_PM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime and endTime must be on the same day");
    }

    @Test
    void minRatingBelowZeroIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, -0.1, null, null);

        assertThat(errorsOf(request)).containsExactly("minRating must be between 0 and 5");
    }

    @Test
    void minRatingAboveFiveIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, 5.1, null, null);

        assertThat(errorsOf(request)).containsExactly("minRating must be between 0 and 5");
    }

    @Test
    void minRatingOfZeroAndFiveAreAccepted() {
        SearchMaidsRequest zero = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, 0.0, null, null);
        SearchMaidsRequest five = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, 5.0, null, null);

        assertThat(errorsOf(zero)).isEmpty();
        assertThat(errorsOf(five)).isEmpty();
    }

    @Test
    void maxPriceOfZeroIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, null, BigDecimal.ZERO, null);

        assertThat(errorsOf(request)).containsExactly("maxPricePerHour must be greater than 0");
    }

    @Test
    void negativeMaxPriceIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, null, BigDecimal.valueOf(-50), null);

        assertThat(errorsOf(request)).containsExactly("maxPricePerHour must be greater than 0");
    }

    @Test
    void positiveMaxPriceIsAccepted() {
        SearchMaidsRequest request = new SearchMaidsRequest("Koramangala", ServiceType.CLEANING, null, null, null, null, BigDecimal.valueOf(200), null);

        assertThat(errorsOf(request)).isEmpty();
    }

    private List<String> errorsOf(SearchMaidsRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
