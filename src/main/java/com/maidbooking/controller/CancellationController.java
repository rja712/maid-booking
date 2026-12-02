package com.maidbooking.controller;

import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancelBookingResponse;
import com.maidbooking.service.cancellation.CancellationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cancellations")
public class CancellationController {

    private final CancellationService cancellationService;

    @PostMapping
    public CancelBookingResponse cancelBooking(@Valid @RequestBody CancelBookingRequest request) {
        return cancellationService.cancel(request);
    }
}
