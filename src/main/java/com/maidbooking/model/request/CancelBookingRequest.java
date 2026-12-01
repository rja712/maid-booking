package com.maidbooking.model.request;

import com.maidbooking.model.enums.CancellationScope;

public record CancelBookingRequest(CancellationScope scope, String occurrenceId, String reason) {
}
