package com.prbuddy.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtilTest — Unit Tests for Token Generation and Validation
 *
 * This component is critical for security. We must verify that:
 * 1. Tokens are generated correctly with the right claims.
 * 2. Valid tokens are parsed successfully.
 * 3. Invalid/tampered tokens throw exceptions.
 * 4. Expired tokens are rejected (we'll simulate expiration).
 */
class JwtUtilTest {

    private JwtUtil jwtUtil;
    
    // A secure 32-byte secret (256 bits) required by HMAC-SHA256
    private static final String TEST_SECRET = "this-is-a-very-secure-test-secret-key-that-is-long-enough";
    private static final long TEST_EXPIRATION_MS = 3600000; // 1 hour

    @BeforeEach
    void setUp() throws Exception {
        jwtUtil = new JwtUtil();

        // Since JwtUtil uses @Value, we use reflection to set the private fields
        // for testing, avoiding the need to load the full Spring context.
        setPrivateField(jwtUtil, "secret", TEST_SECRET);
        setPrivateField(jwtUtil, "expirationMs", TEST_EXPIRATION_MS);
    }

    @Test
    @DisplayName("Should generate a valid JWT containing user ID and username")
    void generateToken_createsValidJwt() {
        String token = jwtUtil.generateToken(42L, "octocat");

        assertNotNull(token);
        assertTrue(token.startsWith("eyJ")); // All JWTs start with 'eyJ'
    }

    @Test
    @DisplayName("Should validate a correctly signed JWT and extract claims")
    void validateToken_extractsClaims() {
        String token = jwtUtil.generateToken(42L, "octocat");

        Claims claims = jwtUtil.validateToken(token);

        assertEquals("42", claims.getSubject());
        assertEquals("octocat", claims.get("username", String.class));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    @DisplayName("isTokenValid should return true for a valid token")
    void isTokenValid_validToken_returnsTrue() {
        String token = jwtUtil.generateToken(42L, "octocat");

        assertTrue(jwtUtil.isTokenValid(token));
    }

    @Test
    @DisplayName("isTokenValid should return false for a tampered token")
    void isTokenValid_tamperedToken_returnsFalse() {
        String token = jwtUtil.generateToken(42L, "octocat");
        // Tamper with the token by appending a character to the signature
        String tamperedToken = token + "x";

        assertFalse(jwtUtil.isTokenValid(tamperedToken));
    }

    @Test
    @DisplayName("isTokenValid should return false for complete garbage")
    void isTokenValid_garbage_returnsFalse() {
        assertFalse(jwtUtil.isTokenValid("not.a.real.jwt"));
    }

    @Test
    @DisplayName("validateToken should throw exception for tampered token")
    void validateToken_tamperedToken_throwsException() {
        String token = jwtUtil.generateToken(42L, "octocat");
        String tamperedToken = token + "x";

        assertThrows(JwtException.class, () -> {
            jwtUtil.validateToken(tamperedToken);
        });
    }

    @Test
    @DisplayName("Should correctly extract username using helper method")
    void getUsernameFromToken_extractsCorrectly() {
        String token = jwtUtil.generateToken(99L, "springdev");

        String extractedUsername = jwtUtil.getUsernameFromToken(token);

        assertEquals("springdev", extractedUsername);
    }

    @Test
    @DisplayName("Should correctly extract user ID using helper method")
    void getUserIdFromToken_extractsCorrectly() {
        String token = jwtUtil.generateToken(99L, "springdev");

        Long extractedId = jwtUtil.getUserIdFromToken(token);

        assertEquals(99L, extractedId);
    }

    @Test
    @DisplayName("Should reject expired tokens")
    void expiredToken_isRejected() throws Exception {
        // Temporarily set expiration to 0 milliseconds
        setPrivateField(jwtUtil, "expirationMs", 0L);
        
        String token = jwtUtil.generateToken(42L, "octocat");

        // The token is instantly expired
        assertFalse(jwtUtil.isTokenValid(token));
        
        assertThrows(JwtException.class, () -> {
            jwtUtil.validateToken(token);
        });
    }

    /**
     * Helper method to set private fields using reflection.
     */
    private void setPrivateField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
