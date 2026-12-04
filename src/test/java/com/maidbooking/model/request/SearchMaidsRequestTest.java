package com.maidbooking.model.request;

import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchMaidsRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static final List<String> LOCALITIES = List.of("Koramangala");
    private static final List<ServiceType> CLEANING = List.of(ServiceType.CLEANING);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalTime TEN_AM = LocalTime.of(10, 0);
    private static final LocalTime TWELVE_PM = LocalTime.of(12, 0);

    @Test
    void requestWithDateAloneIsValid() {
        SearchMaidsRequest request = new SearchMaidsRequest(null, null, MONDAY, null, null, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void emptyLocalitiesAndServiceTypesAreValid() {
        SearchMaidsRequest request = new SearchMaidsRequest(List.of(), List.of(), MONDAY, null, null, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void manyLocalitiesAndServiceTypesAreValid() {
        SearchMaidsRequest request = new SearchMaidsRequest(List.of("Koramangala", "Whitefield"), List.of(ServiceType.CLEANING, ServiceType.COOKING), MONDAY, null, null, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void dateTogetherWithTimeRangeIsValid() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, TEN_AM, TWELVE_PM, null, null, null);

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void dateIsRequired() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, null, null, null, null, null, null);

        assertThat(errorsOf(request)).containsExactly("date is required");
    }

    @Test
    void startTimeWithoutEndTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, TEN_AM, null, null, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime and endTime must be given together");
    }

    @Test
    void endTimeWithoutStartTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, TWELVE_PM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("startTime and endTime must be given together");
    }

    @Test
    void endTimeBeforeStartTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, TWELVE_PM, TEN_AM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("endTime must be after startTime");
    }

    @Test
    void endTimeEqualToStartTimeIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, TEN_AM, TEN_AM, null, null, null);

        assertThat(errorsOf(request)).containsExactly("endTime must be after startTime");
    }

    @Test
    void minRatingBelowZeroIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, -0.1, null, null);

        assertThat(errorsOf(request)).containsExactly("minRating must be between 0 and 5");
    }

    @Test
    void minRatingAboveFiveIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, 5.1, null, null);

        assertThat(errorsOf(request)).containsExactly("minRating must be between 0 and 5");
    }

    @Test
    void minRatingOfZeroAndFiveAreAccepted() {
        SearchMaidsRequest zero = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, 0.0, null, null);
        SearchMaidsRequest five = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, 5.0, null, null);

        assertThat(errorsOf(zero)).isEmpty();
        assertThat(errorsOf(five)).isEmpty();
    }

    @Test
    void maxPriceOfZeroIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, null, BigDecimal.ZERO, null);

        assertThat(errorsOf(request)).containsExactly("maxPricePerHour must be greater than 0");
    }

    @Test
    void negativeMaxPriceIsRejected() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, null, BigDecimal.valueOf(-50), null);

        assertThat(errorsOf(request)).containsExactly("maxPricePerHour must be greater than 0");
    }

    @Test
    void positiveMaxPriceIsAccepted() {
        SearchMaidsRequest request = new SearchMaidsRequest(LOCALITIES, CLEANING, MONDAY, null, null, null, BigDecimal.valueOf(200), null);

        assertThat(errorsOf(request)).isEmpty();
    }

    private List<String> errorsOf(SearchMaidsRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
