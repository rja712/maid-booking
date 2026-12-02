package com.maidbooking.model.request;

import com.maidbooking.model.enums.CancellationScope;
import jakarta.validation.constraints.NotNull;

public record CancelBookingRequest(

        @NotNull(message = "scope is required")
        CancellationScope scope,

        @NotNull(message = "id is required")
        Long id) {
}
