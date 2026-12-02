package com.maidbooking.controller;

import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.response.MakePaymentResponse;
import com.maidbooking.service.payment.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<MakePaymentResponse> pay(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                   @Valid @RequestBody MakePaymentRequest request) {

        MakePaymentResponse response = paymentService.pay(idempotencyKey, request);

        HttpStatus httpStatus = switch (response.status()) {
            case SUCCESS -> HttpStatus.CREATED;
            case PENDING -> HttpStatus.ACCEPTED;
            case FAILED -> HttpStatus.PAYMENT_REQUIRED;
        };

        return ResponseEntity.status(httpStatus).body(response);
    }
}
