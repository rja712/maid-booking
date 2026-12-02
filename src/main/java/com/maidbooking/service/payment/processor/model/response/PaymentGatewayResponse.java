package com.maidbooking.service.payment.processor.model.response;

import com.maidbooking.model.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
public class PaymentGatewayResponse {

    private final PaymentStatus status;

    private final String gatewayReference;

    public static PaymentGatewayResponse unknown() {
        return new PaymentGatewayResponse(PaymentStatus.PENDING, null);
    }
}
