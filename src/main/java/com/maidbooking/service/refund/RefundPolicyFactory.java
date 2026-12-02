package com.maidbooking.service.refund;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RefundPolicyFactory {

    private final List<RefundPolicy> policies;

    @Value("${booking.refund.policy}")
    private RefundPolicyType type;

    private RefundPolicy activePolicy;

    @PostConstruct
    void selectActivePolicy() {
        activePolicy = policies.stream()
                .filter(policy -> policy.getRefundPolicyType() == type)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no refund policy found for type " + type));
    }

    public RefundPolicy refundPolicy() {
        return activePolicy;
    }
}
