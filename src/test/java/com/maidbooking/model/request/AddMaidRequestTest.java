package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AddMaidRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void requestWithNonOverlappingWorkingHoursIsValid() {
        AddMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 12), hours(DayOfWeek.MONDAY, 14, 18), hours(DayOfWeek.TUESDAY, 9, 17));

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void workingHoursThatTouchEachOtherAreAccepted() {
        AddMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 12), hours(DayOfWeek.MONDAY, 12, 15));

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void overlappingWorkingHoursOnTheSameDayAreRejected() {
        AddMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 13), hours(DayOfWeek.MONDAY, 12, 15));

        assertThat(errorsOf(request)).containsExactly("working hours must not overlap on any day");
    }

    @Test
    void sameHoursOnDifferentDaysAreAccepted() {
        AddMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 13), hours(DayOfWeek.TUESDAY, 9, 13));

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void missingWorkingHoursReportsOnlyTheRequiredMessage() {
        AddMaidRequest request = requestWith((List<AddMaidRequest.WorkingHours>) null);

        assertThat(errorsOf(request)).containsExactly("workingHours is required");
    }

    @Test
    void emptyEntryInWorkingHoursReportsOnlyTheEmptyEntryMessage() {
        AddMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 12), null);

        assertThat(errorsOf(request)).containsExactly("workingHours must not contain empty entries");
    }

    @Test
    void workingHoursWithEndBeforeStartReportsOnlyThatMessage() {
        AddMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 12, 9), hours(DayOfWeek.MONDAY, 10, 11));

        assertThat(errorsOf(request)).containsExactly("endTime must be after startTime");
    }

    @Test
    void workingHoursWithMissingDayReportsOnlyThatMessage() {
        AddMaidRequest request = requestWith(hours(null, 9, 12), hours(DayOfWeek.MONDAY, 10, 11));

        assertThat(errorsOf(request)).containsExactly("dayOfWeek is required");
    }

    private AddMaidRequest requestWith(AddMaidRequest.WorkingHours... workingHours) {
        return requestWith(Arrays.asList(workingHours));
    }

    private AddMaidRequest requestWith(List<AddMaidRequest.WorkingHours> workingHours) {
        return new AddMaidRequest("Asha", "123456789012", Gender.FEMALE, "Koramangala", Set.of(ServiceType.CLEANING), BigDecimal.valueOf(250), workingHours);
    }

    private AddMaidRequest.WorkingHours hours(DayOfWeek day, int fromHour, int toHour) {
        return new AddMaidRequest.WorkingHours(day, LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0));
    }

    private List<String> errorsOf(AddMaidRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
