package com.maidbooking.lock;

import com.maidbooking.exception.LockBusyException;
import com.maidbooking.exception.LockUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.redisson.client.RedisException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "booking.lock.type", havingValue = "redis")
public class RedissonLockProvider implements LockProvider {

    private final RedissonClient redissonClient;

    @Value("${booking.lock.wait-timeout}")
    private Duration waitTimeout;

    @Override
    public LockType getLockType() {
        return LockType.REDIS;
    }

    @Override
    public void lock(String key) {
        RLock lock = redissonClient.getLock(key);
        try {
            if (!lock.tryLock(waitTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new LockBusyException(key + " is busy, please try again");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LockBusyException(key + " is busy, please try again");
        } catch (RedisException exception) {
            throw new LockUnavailableException("locking is unavailable, please try again later");
        }
    }

    @Override
    public void unlock(String key) {
        try {
            redissonClient.getLock(key).unlock();
        } catch (IllegalMonitorStateException exception) {
            log.warn("Lock not held at unlock. key={}", key, exception);
        } catch (RedisException exception) {
            log.warn("Redis unreachable at unlock. key={}", key, exception);
        }
    }
}
