package com.maidbooking.lock;

import com.maidbooking.exception.LockBusyException;
import com.maidbooking.lock.factory.LockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalLockProviderTest {

    private LocalLockProvider lockProvider;

    @BeforeEach
    void setUp() {
        lockProvider = new LocalLockProvider();
        ReflectionTestUtils.setField(lockProvider, "waitTimeout", Duration.ofMillis(100));
    }

    @Test
    void typeIsLocal() {
        assertThat(lockProvider.getLockType()).isEqualTo(LockType.LOCAL);
    }

    @Test
    void sameKeyCanBeLockedAgainAfterUnlock() {
        lockProvider.lock("maid:1");
        lockProvider.unlock("maid:1");

        assertThatCode(() -> lockInAnotherThread("maid:1")).doesNotThrowAnyException();
    }

    @Test
    void secondCallerGetsLockBusyWhenKeyIsHeld() {
        lockProvider.lock("maid:1");

        assertThatThrownBy(() -> lockInAnotherThread("maid:1"))
                .hasCauseInstanceOf(LockBusyException.class)
                .hasMessageContaining("maid:1 is busy, please try again");

        lockProvider.unlock("maid:1");
    }

    @Test
    void differentKeysDoNotBlockEachOther() {
        lockProvider.lock("maid:1");

        assertThatCode(() -> lockInAnotherThread("maid:2")).doesNotThrowAnyException();

        lockProvider.unlock("maid:1");
    }

    private void lockInAnotherThread(String key) {
        CompletableFuture.runAsync(() -> {
            lockProvider.lock(key);
            lockProvider.unlock(key);
        }).join();
    }
}
