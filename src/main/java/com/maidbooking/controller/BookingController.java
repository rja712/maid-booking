package com.maidbooking.controller;

import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.PlanResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    @PostMapping
    public PlanResponse bookMaid(@RequestBody BookMaidRequest request) {
        throw new UnsupportedOperationException("TODO");
    }
}
