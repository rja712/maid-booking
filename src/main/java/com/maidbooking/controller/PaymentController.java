package com.maidbooking.controller;

import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.response.ErrorResponse;
import com.maidbooking.model.response.MakePaymentResponse;
import com.maidbooking.service.payment.BookingPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Payments", description = "Pay for a booking plan")
@RequiredArgsConstructor
@RequestMapping("/api/payments")
public class PaymentController {

    private final BookingPaymentService bookingPaymentService;

    @Operation(summary = "Pay for a booking plan", description = "Pays the whole plan in one go. Send a unique Idempotency-Key header. The same key again returns the same payment and does not charge twice.")
    @ApiResponse(responseCode = "201", description = "Payment succeeded. Plan is CONFIRMED.")
    @ApiResponse(responseCode = "202", description = "Gateway has not answered yet. Payment is PENDING and is settled by a background job.")
    @ApiResponse(responseCode = "402", description = "Payment failed. Plan is TERMINATED and the slot is free. Book again to retry.")
    @ApiResponse(responseCode = "400", description = "Missing Idempotency-Key header or invalid body", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Booking plan not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Plan is not RESERVED, hold time is over, or the maid is busy with another request", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    public ResponseEntity<MakePaymentResponse> pay(@Parameter(description = "Unique key for this payment. Send the same key only to retry the same payment.", example = "pay-001") @RequestHeader("Idempotency-Key") String idempotencyKey,
                                                   @Valid @RequestBody MakePaymentRequest request) {

        MakePaymentResponse response = bookingPaymentService.pay(idempotencyKey, request);

        HttpStatus httpStatus = switch (response.status()) {
            case SUCCESS -> HttpStatus.CREATED;
            case PENDING -> HttpStatus.ACCEPTED;
            case FAILED -> HttpStatus.PAYMENT_REQUIRED;
        };

        return ResponseEntity.status(httpStatus).body(response);
    }
}
