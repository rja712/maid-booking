package com.maidbooking.service.payment.processor.model.request;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
public class PaymentGatewayRequest {

    private final Long paymentId;

    private final BigDecimal amount;
}
