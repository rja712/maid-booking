package com.maidbooking.lock;

import com.maidbooking.exception.LockBusyException;
import com.maidbooking.exception.LockUnavailableException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockType;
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

    @Value("${booking.lock.redis.key-prefix}")
    private String keyPrefix;

    @Override
    public LockType getLockType() {
        return LockType.REDIS;
    }

    @Override
    public void lock(String key) {
        String redisKey = keyPrefix + key;
        RLock lock = redissonClient.getLock(redisKey);
        try {
            // No lease time: Redisson watchdog holds a 30s TTL and renews it every 10s until unlock.
            if (!lock.tryLock(waitTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new LockBusyException(key + " is busy, please try again");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LockUnavailableException("Interrupted while acquiring lock: " + key, exception);
        } catch (RedisException exception) {
            throw new LockUnavailableException("locking is unavailable, please try again later", exception);
        }
    }

    @Override
    public void unlock(String key) {
        try {
            String redisKey = keyPrefix + key;
            redissonClient.getLock(redisKey).unlock();
        } catch (IllegalMonitorStateException exception) {
            log.warn("Lock not held at unlock. key={}", key, exception);
        } catch (RedisException exception) {
            log.warn("Redis unreachable at unlock. key={}", key, exception);
        } catch (RuntimeException exception) {
            log.error("Lock release failed. key={}", key, exception);
        }
    }
}
