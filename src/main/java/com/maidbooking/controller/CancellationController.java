package com.maidbooking.controller;

import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancelBookingResponse;
import com.maidbooking.model.response.ErrorResponse;
import com.maidbooking.service.cancellation.CancellationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Cancellations", description = "Cancel a visit or a whole plan")
@RequiredArgsConstructor
@RequestMapping("/api/cancellations")
public class CancellationController {

    private final CancellationService cancellationService;

    @Operation(summary = "Cancel a visit or a whole plan", description = "Cancels visits that have not started. WHOLE_PLAN cancels every future visit and the plan becomes TERMINATED. SINGLE_VISIT cancels one visit. A RECURRING plan stays CONFIRMED, an INSTANT or SCHEDULED plan becomes TERMINATED. One refund is saved per cancelled visit and paid later by the refund job.")
    @ApiResponse(responseCode = "200", description = "Visits cancelled. Empty list if there was nothing left to cancel.")
    @ApiResponse(responseCode = "400", description = "Missing scope or id", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Visit or plan not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Plan is not CONFIRMED (unpaid, or already TERMINATED)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    public CancelBookingResponse cancelBooking(@Valid @RequestBody CancelBookingRequest request) {
        return cancellationService.cancel(request);
    }
}
