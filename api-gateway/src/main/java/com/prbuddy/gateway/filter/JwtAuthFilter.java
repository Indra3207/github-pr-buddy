package com.prbuddy.gateway.filter;

import com.prbuddy.gateway.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * JwtAuthFilter — Global Gateway Filter for JWT Validation
 *
 * WHY THIS CLASS EXISTS:
 * The API Gateway is the single entry point for all requests. Before forwarding
 * requests to backend services, it must verify that the caller is authenticated.
 * This filter checks the JWT token on every request (except public endpoints).
 *
 * HOW IT WORKS:
 * 1. Request arrives at the gateway.
 * 2. This filter checks: is this a public path (like /api/auth/login)?
 *    → If yes: let it through without a token.
 * 3. If not public: extract the Authorization header.
 * 4. Validate the JWT (signature + expiration).
 * 5. If valid: forward the request to the backend service.
 * 6. If invalid/missing: return 401 Unauthorized immediately.
 *
 * KEY INTERFACES:
 * - GlobalFilter: Applied to ALL routes automatically. No need to attach
 *   it to specific routes in GatewayConfig.
 * - Ordered: Controls the filter execution order. Lower numbers run first.
 *   We use -1 so this filter runs before any other custom filters.
 *
 * WHY REACTIVE (Mono/ServerWebExchange):
 * The gateway is built on WebFlux (reactive). Unlike auth-service's servlet
 * filters, gateway filters use reactive types:
 *   - ServerWebExchange instead of HttpServletRequest
 *   - Mono<Void> instead of void return
 *   - chain.filter() instead of filterChain.doFilter()
 *
 * The reactive model is non-blocking — the gateway can handle many concurrent
 * connections efficiently, which is ideal for a gateway's job.
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);

    private final JwtUtil jwtUtil;

    /**
     * Paths that don't require JWT authentication.
     * These are the OAuth login endpoints — you can't require a token
     * for the flow that gives you a token in the first place.
     */
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/github/callback"
    );

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Step 1: Check if this is a public path
        if (isPublicPath(path)) {
            log.debug("Public path '{}' — skipping JWT validation", path);
            return chain.filter(exchange);
        }

        // Step 2: Extract the Authorization header
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header for path '{}'", path);
            return unauthorized(exchange);
        }

        // Step 3: Extract and validate the JWT
        String token = authHeader.substring(7); // Remove "Bearer " prefix

        if (!jwtUtil.isTokenValid(token)) {
            log.warn("Invalid JWT for path '{}'", path);
            return unauthorized(exchange);
        }

        log.debug("JWT validated successfully for path '{}'", path);

        // Step 4: Forward the request to the backend service
        return chain.filter(exchange);
    }

    /**
     * Returns -1 so this filter runs before other filters.
     * Ordered.HIGHEST_PRECEDENCE is Integer.MIN_VALUE — we don't need
     * to go that extreme. -1 is enough to run before default filters.
     */
    @Override
    public int getOrder() {
        return -1;
    }

    /**
     * Checks if the request path is in the public paths list.
     */
    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    /**
     * Returns a 401 Unauthorized response and stops the filter chain.
     *
     * exchange.getResponse().setComplete() tells WebFlux:
     * "The response is done. Don't forward the request to any backend service."
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }
}
