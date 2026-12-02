package com.maidbooking.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Maid Booking API",
        version = "1.0",
        description = "Add maids, search them, book, pay and cancel. Every error comes back as {\"message\": \"...\"}."))
public class OpenApiConfig {
}
