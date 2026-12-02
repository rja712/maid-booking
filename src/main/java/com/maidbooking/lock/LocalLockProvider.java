package com.maidbooking.lock;

import com.maidbooking.exception.LockUnavailableException;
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
    public LockType type() {
        return LockType.LOCAL;
    }

    @Override
    public void lock(String key) {
        ReentrantLock lock = locks.computeIfAbsent(key, newKey -> new ReentrantLock(true));
        boolean acquired = tryAcquire(lock);
        if (!acquired) {
            throw new LockUnavailableException(key + " is busy, please try again");
        }
    }

    @Override
    public void unlock(String key) {
        locks.get(key).unlock();
    }

    private boolean tryAcquire(ReentrantLock lock) {
        try {
            return lock.tryLock(waitTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
