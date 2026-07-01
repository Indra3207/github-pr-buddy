package com.prbuddy.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gateway Route Configuration
 *
 * This class defines HOW the gateway routes incoming requests to backend services.
 *
 * Think of it like a traffic controller:
 *   - Request to /api/auth/**  → forwarded to auth-service (port 8081)
 *   - Request to /api/pr/**    → forwarded to pr-service (port 8082)
 *   - Request to /api/analysis/** → forwarded to analysis-service (port 8083)
 *
 * Why Java config instead of YAML config?
 *   - Java config gives you type safety and IDE autocomplete.
 *   - It's easier to add filters (e.g., JWT validation) later.
 *   - YAML routes work too, but Java config scales better for our use case.
 *
 * How it works:
 *   1. Chrome Extension sends a request to http://localhost:8080/api/pr/...
 *   2. Gateway matches the path pattern "/api/pr/**"
 *   3. Gateway forwards the request to http://localhost:8082/api/pr/...
 *   4. The response flows back through the gateway to the extension.
 */
@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()

                // Route 1: Auth Service
                // Any request starting with /api/auth/ goes to auth-service on port 8081
                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        .uri("http://localhost:8081"))

                // Route 2: PR Service
                // Any request starting with /api/pr/ goes to pr-service on port 8082
                .route("pr-service", r -> r
                        .path("/api/pr/**")
                        .uri("http://localhost:8082"))

                // Route 3: Analysis Service
                // Any request starting with /api/analysis/ goes to analysis-service on port 8083
                .route("analysis-service", r -> r
                        .path("/api/analysis/**")
                        .uri("http://localhost:8083"))

                .build();
    }
}
