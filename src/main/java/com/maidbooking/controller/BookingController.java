package com.maidbooking.controller;

import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.BookingResponse;
import com.maidbooking.model.response.ErrorResponse;
import com.maidbooking.service.booking.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Bookings", description = "Book a maid")
@RequiredArgsConstructor
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "Book a maid", description = "Creates a booking plan with one or more visits. The plan is RESERVED for 15 minutes and must be paid in that time.")
    @ApiResponse(responseCode = "201", description = "Plan created as RESERVED, with its visits and holdExpiresAt")
    @ApiResponse(responseCode = "400", description = "Invalid request, start too soon, bad cron, or a service the maid does not offer", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Maid not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Maid not working at that time, already booked, or busy with another request", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse bookMaid(@Valid @RequestBody BookMaidRequest request) {
        return bookingService.bookMaid(request);
    }
}
