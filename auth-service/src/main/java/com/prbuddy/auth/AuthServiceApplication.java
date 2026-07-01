package com.prbuddy.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Auth Service — Entry Point
 *
 * This service will handle:
 *   1. GitHub OAuth2 login flow
 *   2. JWT token generation and validation
 *   3. User information storage
 *
 * For now (Phase 1), it only boots up with a minimal security configuration.
 * No endpoints or business logic yet.
 *
 * Runs on port 8081 (configured in application.yml).
 */
@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
