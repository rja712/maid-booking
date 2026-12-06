package com.maidbooking.service.refund.factory;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RefundPolicyFactory {

    private final List<RefundPolicy> policies;

    @Value("${booking.refund.policy}")
    private RefundPolicyType refundPolicyType;

    public RefundPolicy refundPolicy() {
        return policies.stream()
                .filter(policy -> policy.getRefundPolicyType() == refundPolicyType)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no refund policy found for type " + refundPolicyType));
    }
}
