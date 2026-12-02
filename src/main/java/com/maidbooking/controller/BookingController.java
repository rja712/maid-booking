package com.maidbooking.controller;

import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.BookingPlanResponse;
import com.maidbooking.service.booking.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingPlanResponse bookMaid(@Valid @RequestBody BookMaidRequest request) {
        return bookingService.bookMaid(request);
    }
}
