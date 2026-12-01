package com.maidbooking.controller;

import com.maidbooking.model.request.PaymentRequest;
import com.maidbooking.model.response.PaymentResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @PostMapping
    public PaymentResponse pay(@RequestBody PaymentRequest request) {
        throw new UnsupportedOperationException("TODO");
    }
}
