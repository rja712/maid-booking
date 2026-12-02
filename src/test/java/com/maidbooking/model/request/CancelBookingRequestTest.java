package com.maidbooking.model.request;

import com.maidbooking.model.enums.CancellationScope;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CancelBookingRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void singleVisitWithIdIsValid() {
        assertThat(errorsOf(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, 7L))).isEmpty();
    }

    @Test
    void wholePlanWithIdIsValid() {
        assertThat(errorsOf(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, 3L))).isEmpty();
    }

    @Test
    void idIsRequired() {
        assertThat(errorsOf(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, null))).containsExactly("id is required");
    }

    @Test
    void scopeIsRequired() {
        assertThat(errorsOf(new CancelBookingRequest(null, 3L))).containsExactly("scope is required");
    }

    private List<String> errorsOf(CancelBookingRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
