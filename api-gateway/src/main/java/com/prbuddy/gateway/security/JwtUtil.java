package com.prbuddy.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * JwtUtil — JWT Validation for the API Gateway
 *
 * WHY A SEPARATE COPY FROM AUTH-SERVICE:
 * Auth-service and gateway are separate modules — they don't share code.
 * In microservices, you share CONFIGURATION (same secret key), not CODE.
 * This class only validates tokens; it does NOT generate them.
 * Only auth-service generates tokens.
 *
 * WHY THE SAME SECRET KEY:
 * JWT uses symmetric signing (HMAC-SHA256). The same key that signs the
 * token must verify it. Auth-service signs with the key; gateway verifies
 * with the same key. Both read it from the JWT_SECRET environment variable.
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    /**
     * Validates a JWT token and returns true if valid.
     * Checks both signature (was it signed with our key?) and expiration.
     */
    public boolean isTokenValid(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Extracts all claims from a validated token.
     */
    public Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
