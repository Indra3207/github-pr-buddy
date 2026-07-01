package com.prbuddy.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JwtUtil — Generates and Validates JSON Web Tokens
 *
 * WHY THIS CLASS EXISTS:
 * After a user logs in via GitHub OAuth, we need to give them a token
 * that proves their identity on every subsequent request. JWT is that token.
 *
 * HOW JWT WORKS:
 * A JWT has three parts: header.payload.signature
 *   - Header: algorithm (HS256) and type (JWT)
 *   - Payload: "claims" — data we store inside (userId, username, expiration)
 *   - Signature: HMAC-SHA256(header + payload, secret_key)
 *
 * The signature guarantees the token hasn't been tampered with. If someone
 * changes the payload (e.g., changes userId), the signature won't match
 * and validation fails.
 *
 * KEY ANNOTATIONS:
 * - @Component: Makes this a Spring-managed bean, injectable into AuthService.
 * - @Value: Reads the JWT secret and expiration from application.yml.
 *
 * SECURITY NOTE:
 * The secret key MUST be at least 256 bits (32 characters) for HS256.
 * It's read from an environment variable — NEVER hardcoded in source code.
 */
@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    /**
     * Generates a signed JWT for the given user.
     *
     * Claims stored inside the token:
     *   - sub (subject): the user's database ID (as a string)
     *   - username: the GitHub login name
     *   - iat (issued at): when the token was created
     *   - exp (expiration): when the token expires
     *
     * @param userId   The user's database ID
     * @param username The GitHub username
     * @return A signed JWT string
     */
    public String generateToken(Long userId, String username) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMs);

        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();

        log.debug("JWT generated for user '{}' (id={}), expires at {}", username, userId, expiration);
        return token;
    }

    /**
     * Validates a JWT and extracts the claims.
     *
     * Validation checks (performed automatically by jjwt):
     *   1. Is the signature valid? (was it signed with our secret?)
     *   2. Has the token expired?
     *   3. Is the token well-formed?
     *
     * @param token The JWT string to validate
     * @return The claims (payload) if valid
     * @throws JwtException if the token is invalid, expired, or tampered with
     */
    public Claims validateToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Checks if a token is valid without throwing exceptions.
     * Used by the gateway filter for quick validation.
     */
    public boolean isTokenValid(String token) {
        try {
            validateToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Extracts the username from a validated token.
     */
    public String getUsernameFromToken(String token) {
        Claims claims = validateToken(token);
        return claims.get("username", String.class);
    }

    /**
     * Extracts the user ID from a validated token.
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = validateToken(token);
        return Long.parseLong(claims.getSubject());
    }

    /**
     * Converts the secret string into a cryptographic key.
     *
     * Keys.hmacShaKeyFor() creates an HMAC-SHA key from the byte array.
     * The secret must be at least 256 bits (32 bytes) for HS256.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
