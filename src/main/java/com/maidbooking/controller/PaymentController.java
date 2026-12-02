package com.maidbooking.controller;

import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.response.MakePaymentResponse;
import com.maidbooking.service.payment.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MakePaymentResponse pay(@RequestHeader("Idempotency-Key") String idempotencyKey,
                               @Valid @RequestBody MakePaymentRequest request) {
        return paymentService.pay(idempotencyKey, request);
    }
}
