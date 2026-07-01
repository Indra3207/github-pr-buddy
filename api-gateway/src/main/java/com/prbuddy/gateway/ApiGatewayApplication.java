package com.prbuddy.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway — Entry Point
 *
 * This is the main class that starts the API Gateway microservice.
 *
 * What @SpringBootApplication does:
 *   - @Configuration:  Marks this class as a source of bean definitions.
 *   - @EnableAutoConfiguration: Tells Spring Boot to auto-configure based on dependencies.
 *   - @ComponentScan: Scans this package and sub-packages for Spring components.
 *
 * The gateway runs on port 8080 (configured in application.yml).
 * It does NOT contain business logic — it only routes requests to other services.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
