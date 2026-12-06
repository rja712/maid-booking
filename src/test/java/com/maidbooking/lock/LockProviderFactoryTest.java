package com.maidbooking.lock;

import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.lock.factory.LockType;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LockProviderFactoryTest {

    private final LocalLockProvider localLockProvider = new LocalLockProvider();

    @Test
    void givesTheProviderOfTheConfiguredType() {
        assertThat(factoryOf(LockType.LOCAL).lockProvider()).isSameAs(localLockProvider);
    }

    @Test
    void failsWhenNoProviderMatchesTheConfiguredType() {
        assertThatThrownBy(() -> factoryOf(LockType.REDIS).lockProvider())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no lock provider found for type REDIS");
    }

    private LockProviderFactory factoryOf(LockType lockType) {
        LockProviderFactory factory = new LockProviderFactory(List.of(localLockProvider));
        ReflectionTestUtils.setField(factory, "lockType", lockType);
        return factory;
    }
}
