package com.maidbooking.model.request;

import com.maidbooking.model.enums.CancellationScope;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CancelBookingRequest(

        @NotNull(message = "scope is required")
        @Schema(description = "SINGLE_VISIT cancels one visit, WHOLE_PLAN cancels every visit that has not started", example = "SINGLE_VISIT")
        CancellationScope scope,

        @NotNull(message = "id is required")
        @Schema(description = "Visit id for SINGLE_VISIT, plan id for WHOLE_PLAN", example = "13")
        Long id) {
}
