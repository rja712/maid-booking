package com.maidbooking.lock;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LockProviderFactoryTest {

    private final LocalLockProvider localLockProvider = new LocalLockProvider();

    @Test
    void givesTheProviderOfTheConfiguredType() {
        LockProviderFactory factory = new LockProviderFactory(List.of(localLockProvider), LockType.LOCAL);

        assertThat(factory.lockProvider()).isSameAs(localLockProvider);
    }

    @Test
    void failsAtStartupWhenNoProviderMatchesTheConfiguredType() {
        assertThatThrownBy(() -> new LockProviderFactory(List.of(localLockProvider), LockType.REDIS))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no lock provider found for type REDIS");
    }
}
