package com.maidbooking.lock;

import com.maidbooking.exception.LockBusyException;
import com.maidbooking.exception.LockUnavailableException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class LocalLockProvider implements LockProvider {

    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Value("${booking.lock.wait-timeout}")
    private Duration waitTimeout;

    @Override
    public LockType getLockType() {
        return LockType.LOCAL;
    }

    @Override
    public void lock(String key) {
        ReentrantLock lock = locks.computeIfAbsent(key, newKey -> new ReentrantLock(true));
        try {
            if (!lock.tryLock(waitTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new LockBusyException(key + " is busy, please try again");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LockUnavailableException("Interrupted while acquiring lock: " + key, exception);
        }
    }

    @Override
    public void unlock(String key) {
        locks.get(key).unlock();
    }
}
