package com.prbuddy.auth.controller;

import com.prbuddy.auth.dto.AuthResponse;
import com.prbuddy.auth.dto.UserResponse;
import com.prbuddy.auth.security.JwtUtil;
import com.prbuddy.auth.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AuthController — REST Endpoints for Authentication
 *
 * ENDPOINTS:
 *   GET  /api/auth/login           → Returns the GitHub OAuth login URL
 *   GET  /api/auth/github/callback → Handles the GitHub OAuth callback
 *   GET  /api/auth/me              → Returns the authenticated user's profile
 *   POST /api/auth/logout          → Placeholder for logout (JWT is stateless)
 *
 * DESIGN DECISIONS:
 *   - Controllers stay THIN. All business logic is in AuthService.
 *   - The /login endpoint returns the URL instead of redirecting, because
 *     the Chrome Extension controls the browser — it decides when to open the tab.
 *   - The /callback endpoint receives the code from GitHub, processes it,
 *     and returns the JWT. In production with a real extension, this would
 *     redirect back to the extension with the token.
 *   - The /me endpoint requires a valid JWT (extracted from the Authorization header).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    public AuthController(AuthService authService, JwtUtil jwtUtil) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
    }

    /**
     * GET /api/auth/login
     *
     * Returns the GitHub OAuth authorization URL.
     * The Chrome Extension should open this URL in a new browser tab.
     *
     * WHY NOT A REDIRECT:
     * The Chrome Extension needs to control the browser navigation itself.
     * Returning the URL as JSON lets the extension decide how to open it
     * (new tab, popup window, etc.).
     */
    @GetMapping("/login")
    public ResponseEntity<Map<String, String>> login() {
        log.info("Login requested — returning GitHub OAuth URL");
        String authUrl = authService.getGitHubAuthUrl();
        return ResponseEntity.ok(Map.of("loginUrl", authUrl));
    }

    /**
     * GET /api/auth/github/callback?code=TEMP_CODE
     *
     * This is where GitHub redirects after the user authorizes our app.
     * GitHub adds a "code" query parameter that we exchange for an access token.
     *
     * FLOW:
     * 1. GitHub redirects browser here with ?code=xxx
     * 2. Gateway forwards to auth-service (this is a public route)
     * 3. AuthService exchanges code → token → user profile → saves user → generates JWT
     * 4. Returns the JWT to the caller
     *
     * @param code The temporary authorization code from GitHub (single-use, expires in 10 minutes)
     */
    @GetMapping("/github/callback")
    public ResponseEntity<AuthResponse> githubCallback(@RequestParam("code") String code) {
        log.info("GitHub OAuth callback received");
        AuthResponse response = authService.processGitHubCallback(code);
        log.info("Login successful for user '{}'", response.getUsername());
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/auth/me
     *
     * Returns the profile of the currently authenticated user.
     * The user is identified by the JWT in the Authorization header.
     *
     * HOW IT WORKS:
     * 1. The gateway has already validated the JWT (signature + expiration).
     * 2. We extract the userId from the JWT claims.
     * 3. We look up the user in our database.
     * 4. We return their profile as a UserResponse DTO.
     *
     * @param authHeader The "Authorization: Bearer <JWT>" header
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        log.info("Profile requested for user id={}", userId);
        UserResponse user = authService.getUserProfile(userId);
        return ResponseEntity.ok(user);
    }

    /**
     * POST /api/auth/logout
     *
     * In a stateless JWT system, there's no server-side session to invalidate.
     * The Chrome Extension simply deletes the stored JWT from chrome.storage.
     *
     * This endpoint exists for API completeness and returns a confirmation message.
     * In v2, you could implement a token blacklist here (using Redis).
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        log.info("Logout requested");
        return ResponseEntity.ok(Map.of("message", "Logged out successfully. Please delete the token on the client side."));
    }
}
