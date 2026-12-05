package com.maidbooking.lock;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(name = "booking.lock.type", havingValue = "redis")
public class RedissonConfig {

    @Value("${booking.lock.redis.host}")
    private String host;

    @Value("${booking.lock.redis.port}")
    private int port;

    @Value("${booking.lock.redis.timeout}")
    private Duration timeout;

    @Value("${booking.lock.redis.connect-timeout}")
    private Duration connectTimeout;

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() {

        Config config = new Config();
        config.useSingleServer()
                .setAddress("redis://" + host + ":" + port)
                .setTimeout((int) timeout.toMillis())
                .setConnectTimeout((int) connectTimeout.toMillis());

        return Redisson.create(config);
    }
}
