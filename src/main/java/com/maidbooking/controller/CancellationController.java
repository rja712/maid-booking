package com.maidbooking.controller;

import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancellationResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/booking-plans/{bookingPlanId}/cancellations")
public class CancellationController {

    @PostMapping
    public CancellationResponse cancelBooking(@PathVariable Long bookingPlanId, @RequestBody CancelBookingRequest request) {
        throw new UnsupportedOperationException("TODO");
    }
}
