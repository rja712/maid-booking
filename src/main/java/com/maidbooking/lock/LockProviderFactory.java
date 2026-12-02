package com.maidbooking.lock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LockProviderFactory {

    private final LockProvider activeProvider;

    public LockProviderFactory(List<LockProvider> providers, @Value("${booking.lock.type}") LockType type) {
        this.activeProvider = providers.stream()
                .filter(provider -> provider.getLockType() == type)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no lock provider found for type " + type));
    }

    public LockProvider lockProvider() {
        return activeProvider;
    }
}
