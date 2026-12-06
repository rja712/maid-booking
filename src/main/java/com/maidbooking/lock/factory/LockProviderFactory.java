package com.maidbooking.lock.factory;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class LockProviderFactory {

    private final List<LockProvider> providers;

    @Value("${booking.lock.type}")
    private LockType lockType;

    public LockProvider lockProvider() {
        return providers.stream()
                .filter(provider -> provider.getLockType() == lockType)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no lock provider found for type " + lockType));
    }
}
