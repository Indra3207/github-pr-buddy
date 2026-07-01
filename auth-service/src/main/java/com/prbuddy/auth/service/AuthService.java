package com.prbuddy.auth.service;

import com.prbuddy.auth.dto.AuthResponse;
import com.prbuddy.auth.dto.GitHubTokenResponse;
import com.prbuddy.auth.dto.GitHubUserResponse;
import com.prbuddy.auth.dto.UserResponse;
import com.prbuddy.auth.entity.UserEntity;
import com.prbuddy.auth.repository.UserRepository;
import com.prbuddy.auth.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;
import java.util.Optional;

/**
 * AuthService — Business Logic for Authentication
 *
 * WHY THIS CLASS EXISTS:
 * This is the orchestrator for the entire OAuth flow. It handles:
 *   1. Exchanging the GitHub authorization code for an access token
 *   2. Fetching the user's GitHub profile
 *   3. Saving/updating the user in PostgreSQL
 *   4. Generating a JWT for the user
 *
 * WHY WebClient INSTEAD OF RestTemplate:
 * RestTemplate is in maintenance mode — Spring recommends WebClient for new projects.
 * WebClient can be used in both blocking and non-blocking modes. Here we use it
 * in blocking mode (.block()) because auth-service runs on Tomcat (servlet-based).
 * The .block() call waits for the response, just like RestTemplate would.
 *
 * WHY MANUAL OAUTH INSTEAD OF SPRING OAuth2 CLIENT:
 * Spring's OAuth2 Client is designed for session-based web apps. Our use case
 * (Chrome Extension + REST API + JWT) is better served by explicit HTTP calls.
 * This way you see exactly what happens at each step — no magic.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final WebClient webClient;

    @Value("${github.oauth.client-id}")
    private String clientId;

    @Value("${github.oauth.client-secret}")
    private String clientSecret;

    @Value("${github.oauth.redirect-uri}")
    private String redirectUri;

    /**
     * Constructor injection.
     *
     * WebClient.builder().build() creates a general-purpose HTTP client.
     * Unlike Feign (which is declarative), WebClient is imperative —
     * you build the request step by step. Both approaches are valid.
     * Feign is better for repeated service-to-service calls.
     * WebClient is better for one-off or varied HTTP calls like OAuth.
     */
    public AuthService(UserRepository userRepository, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.webClient = WebClient.builder().build();
    }

    /**
     * Builds the GitHub OAuth authorization URL.
     * The Chrome Extension should open this URL in a browser tab.
     *
     * Parameters in the URL:
     *   - client_id: Identifies our application to GitHub
     *   - redirect_uri: Where GitHub sends the user after they authorize
     *   - scope: What permissions we're requesting
     *     - read:user: Access to the user's profile
     *     - user:email: Access to the user's email address
     */
    public String getGitHubAuthUrl() {
        return "https://github.com/login/oauth/authorize"
                + "?client_id=" + clientId
                + "&redirect_uri=" + redirectUri
                + "&scope=read:user,user:email";
    }

    /**
     * Processes the GitHub OAuth callback — the core of the login flow.
     *
     * STEP BY STEP:
     * 1. GitHub redirected the user to our callback with a temporary "code".
     * 2. We exchange this code for a GitHub access token (server-to-server call).
     * 3. We use the access token to fetch the user's GitHub profile.
     * 4. We save or update the user in our database.
     * 5. We generate our own JWT with the user's info.
     * 6. We return the JWT to the caller.
     *
     * @param code The temporary authorization code from GitHub
     * @return AuthResponse containing the JWT token
     */
    public AuthResponse processGitHubCallback(String code) {
        log.info("Processing GitHub OAuth callback...");

        // Step 1: Exchange the code for a GitHub access token
        GitHubTokenResponse tokenResponse = exchangeCodeForToken(code);
        log.debug("GitHub access token obtained");

        // Step 2: Fetch user profile from GitHub
        GitHubUserResponse githubUser = fetchGitHubUser(tokenResponse.getAccessToken());
        log.info("GitHub user fetched: {} (id={})", githubUser.getLogin(), githubUser.getId());

        // Step 3: Save or update user in our database
        UserEntity user = saveOrUpdateUser(githubUser);
        log.info("User saved/updated: {} (db id={})", user.getUsername(), user.getId());

        // Step 4: Generate our JWT
        String jwt = jwtUtil.generateToken(user.getId(), user.getUsername());
        log.info("JWT generated for user '{}'", user.getUsername());

        return new AuthResponse(jwt, user.getUsername());
    }

    /**
     * Returns the profile of a user given their database ID.
     * Used by the /api/auth/me endpoint.
     *
     * @param userId The user's database ID (extracted from their JWT)
     * @return UserResponse DTO with profile information
     */
    public UserResponse getUserProfile(Long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setGithubId(user.getGithubId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setCreatedAt(user.getCreatedAt());
        return response;
    }

    // ==================== Private Helper Methods ====================

    /**
     * Exchanges the temporary authorization code for a GitHub access token.
     *
     * This is a server-to-server call. The browser never sees the client_secret
     * or the access token — both stay on the server side.
     *
     * POST https://github.com/login/oauth/access_token
     * Body: client_id, client_secret, code
     * Accept: application/json
     */
    private GitHubTokenResponse exchangeCodeForToken(String code) {
        return webClient.post()
                .uri("https://github.com/login/oauth/access_token")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(new TokenRequest(clientId, clientSecret, code))
                .retrieve()
                .bodyToMono(GitHubTokenResponse.class)
                .block();  // .block() makes this synchronous (waits for the response)
    }

    /**
     * Fetches the authenticated user's profile from GitHub.
     *
     * GET https://api.github.com/user
     * Authorization: Bearer <github_access_token>
     */
    private GitHubUserResponse fetchGitHubUser(String accessToken) {
        return webClient.get()
                .uri("https://api.github.com/user")
                .header("Authorization", "Bearer " + accessToken)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .bodyToMono(GitHubUserResponse.class)
                .block();
    }

    /**
     * Saves a new user or updates an existing user in our database.
     *
     * Uses the "upsert on re-login" pattern:
     *   - Look up by githubId (the stable natural key)
     *   - If found: update username, email, avatar (they might have changed)
     *   - If not found: create a new record
     */
    private UserEntity saveOrUpdateUser(GitHubUserResponse githubUser) {
        Optional<UserEntity> existing = userRepository.findByGithubId(githubUser.getId());

        UserEntity user;
        if (existing.isPresent()) {
            user = existing.get();
            user.setUsername(githubUser.getLogin());
            user.setEmail(githubUser.getEmail());
            user.setAvatarUrl(githubUser.getAvatarUrl());
            user.setUpdatedAt(Instant.now());
        } else {
            user = new UserEntity();
            user.setGithubId(githubUser.getId());
            user.setUsername(githubUser.getLogin());
            user.setEmail(githubUser.getEmail());
            user.setAvatarUrl(githubUser.getAvatarUrl());
            user.setCreatedAt(Instant.now());
            user.setUpdatedAt(Instant.now());
        }

        return userRepository.save(user);
    }

    /**
     * Inner class for the GitHub token exchange request body.
     * This gets serialized to JSON by WebClient automatically.
     */
    private record TokenRequest(String client_id, String client_secret, String code) {}
}
