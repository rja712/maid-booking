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

class CreateMaidRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void requestWithNonOverlappingWorkingHoursIsValid() {
        CreateMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 12), hours(DayOfWeek.MONDAY, 14, 18), hours(DayOfWeek.TUESDAY, 9, 17));

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void workingHoursThatTouchEachOtherAreAccepted() {
        CreateMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 12), hours(DayOfWeek.MONDAY, 12, 15));

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void overlappingWorkingHoursOnTheSameDayAreRejected() {
        CreateMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 13), hours(DayOfWeek.MONDAY, 12, 15));

        assertThat(errorsOf(request)).containsExactly("working hours must not overlap on any day");
    }

    @Test
    void sameHoursOnDifferentDaysAreAccepted() {
        CreateMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 13), hours(DayOfWeek.TUESDAY, 9, 13));

        assertThat(errorsOf(request)).isEmpty();
    }

    @Test
    void missingWorkingHoursReportsOnlyTheRequiredMessage() {
        CreateMaidRequest request = requestWith((List<CreateMaidRequest.WorkingHours>) null);

        assertThat(errorsOf(request)).containsExactly("workingHours is required");
    }

    @Test
    void emptyEntryInWorkingHoursReportsOnlyTheEmptyEntryMessage() {
        CreateMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 9, 12), null);

        assertThat(errorsOf(request)).containsExactly("workingHours must not contain empty entries");
    }

    @Test
    void workingHoursWithEndBeforeStartReportsOnlyThatMessage() {
        CreateMaidRequest request = requestWith(hours(DayOfWeek.MONDAY, 12, 9), hours(DayOfWeek.MONDAY, 10, 11));

        assertThat(errorsOf(request)).containsExactly("endTime must be after startTime");
    }

    @Test
    void workingHoursWithMissingDayReportsOnlyThatMessage() {
        CreateMaidRequest request = requestWith(hours(null, 9, 12), hours(DayOfWeek.MONDAY, 10, 11));

        assertThat(errorsOf(request)).containsExactly("dayOfWeek is required");
    }

    private CreateMaidRequest requestWith(CreateMaidRequest.WorkingHours... workingHours) {
        return requestWith(Arrays.asList(workingHours));
    }

    private CreateMaidRequest requestWith(List<CreateMaidRequest.WorkingHours> workingHours) {
        return new CreateMaidRequest("Asha", "123456789012", Gender.FEMALE, "Koramangala", Set.of(ServiceType.CLEANING), BigDecimal.valueOf(250), workingHours);
    }

    private CreateMaidRequest.WorkingHours hours(DayOfWeek day, int fromHour, int toHour) {
        return new CreateMaidRequest.WorkingHours(day, LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0));
    }

    private List<String> errorsOf(CreateMaidRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
