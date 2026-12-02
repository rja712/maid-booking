package com.maidbooking.service.payment.processor.implementations;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.service.payment.processor.PaymentProcessor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentProcessorFactory {

    private final List<PaymentProcessor> processors;

    public PaymentProcessor processorFor(PaymentMethod method) {
        return processors.stream()
                .filter(processor -> processor.getPaymentMethod() == method)
                .findFirst()
                .orElseThrow(() -> new InvalidRequestException("payment method " + method + " is not supported"));
    }
}
