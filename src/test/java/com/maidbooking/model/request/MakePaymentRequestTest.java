package com.maidbooking.model.request;

import com.maidbooking.model.enums.PaymentMethod;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MakePaymentRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void requestWithPlanAndMethodIsValid() {
        assertThat(errorsOf(new MakePaymentRequest(1L, PaymentMethod.UPI))).isEmpty();
    }

    @Test
    void bookingPlanIdIsRequired() {
        assertThat(errorsOf(new MakePaymentRequest(null, PaymentMethod.UPI))).containsExactly("bookingPlanId is required");
    }

    @Test
    void methodIsRequired() {
        assertThat(errorsOf(new MakePaymentRequest(1L, null))).containsExactly("method is required");
    }

    private List<String> errorsOf(MakePaymentRequest request) {
        return VALIDATOR.validate(request).stream().map(ConstraintViolation::getMessage).toList();
    }
}
