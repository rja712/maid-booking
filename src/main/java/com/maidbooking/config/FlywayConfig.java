package com.maidbooking.config;

import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlywayConfig {

    @Bean
    public FlywayMigrationStrategy flywayMigrationStrategy() {
        return flyway -> {
            // TODO: repair & clean - to be removed before final submission
            flyway.repair();
            flyway.clean();
            flyway.migrate();
        };
    }
}
