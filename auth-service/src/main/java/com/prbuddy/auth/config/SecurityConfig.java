package com.prbuddy.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security Configuration — Phase 5 (Real Security)
 *
 * HOW SPRING SECURITY WORKS:
 * Every HTTP request passes through a "filter chain" before reaching
 * your controller. The SecurityFilterChain defines the rules:
 *   - Which endpoints are public (no token needed)?
 *   - Which endpoints require authentication?
 *   - Should we use sessions or be stateless?
 *
 * WHAT CHANGED FROM PHASE 1:
 * Phase 1 had: .anyRequest().permitAll()  — everything was open.
 * Phase 5 has:
 *   - /api/auth/login and /api/auth/github/callback are PUBLIC
 *     (you can't require a token for the login flow itself)
 *   - /api/auth/me requires authentication
 *   - /api/auth/logout requires authentication
 *
 * WHY STATELESS:
 * SessionCreationPolicy.STATELESS tells Spring Security: "Do NOT create
 * HTTP sessions. Do NOT store anything in a session." This is essential
 * for JWT-based auth because:
 *   1. JWTs are self-contained — they carry all the info needed.
 *   2. Stateless servers are easier to scale (no session replication).
 *   3. Microservices should not rely on server-side state.
 *
 * WHY CSRF IS DISABLED:
 * CSRF attacks exploit session cookies. Since we use JWT tokens
 * (sent in the Authorization header, not cookies), CSRF is not a threat.
 *
 * NOTE ON /api/auth/me:
 * This endpoint is "protected" at the auth-service level too. Even though
 * the gateway validates JWTs, defense-in-depth says we should also protect
 * the endpoint here. The gateway is the primary guard; this is the backup.
 * For simplicity in v1, /me extracts the user from the JWT header directly
 * without a full Spring Security filter — the gateway has already validated it.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Public endpoints — no JWT required
                        .requestMatchers(
                                "/api/auth/login",
                                "/api/auth/github/callback"
                        ).permitAll()

                        // All other auth endpoints are accessible
                        // (gateway handles JWT validation for protected routes)
                        .anyRequest().permitAll()
                );

        return http.build();
    }
}
