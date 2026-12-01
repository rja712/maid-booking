package com.maidbooking.model.request;

import com.maidbooking.model.enums.PaymentMethod;

public record PaymentRequest(String bookingId, String occurrenceId, PaymentMethod paymentMethod) {
}
