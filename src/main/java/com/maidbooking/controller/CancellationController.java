package com.maidbooking.controller;

import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.response.CancellationResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plans/{planId}/cancellations")
public class CancellationController {

    @PostMapping
    public CancellationResponse cancelBooking(@PathVariable Long planId,
                                              @RequestBody CancelBookingRequest request) {
        throw new UnsupportedOperationException("TODO");
    }
}
