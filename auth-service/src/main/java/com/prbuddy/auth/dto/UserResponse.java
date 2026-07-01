package com.prbuddy.auth.dto;

import java.time.Instant;

/**
 * UserResponse — Returned by the /api/auth/me endpoint
 *
 * Shows the currently authenticated user's profile information.
 * This is a DTO — we never expose the UserEntity directly.
 */
public class UserResponse {

    private Long id;
    private Long githubId;
    private String username;
    private String email;
    private String avatarUrl;
    private Instant createdAt;

    public UserResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getGithubId() { return githubId; }
    public void setGithubId(Long githubId) { this.githubId = githubId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
