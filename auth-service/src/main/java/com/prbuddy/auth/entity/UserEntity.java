package com.prbuddy.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * UserEntity — JPA Entity mapped to the "users" table
 *
 * WHY THIS CLASS EXISTS:
 * After a user logs in via GitHub OAuth, we need to store their profile
 * information in our database. This entity defines the table schema.
 *
 * WHY STORE USERS AT ALL:
 * Even though GitHub handles authentication, we need our own user records:
 *   - To associate PRs with users in future phases.
 *   - To have user data available without calling GitHub's API every time.
 *   - To store app-specific data (preferences, settings) later.
 *
 * KEY FIELDS:
 * - githubId: GitHub's unique numeric ID for the user. This is the natural key
 *   we use to find existing users on re-login. It NEVER changes, unlike usernames.
 * - username: GitHub login name (e.g., "octocat"). Can technically change, but rarely does.
 * - email: Can be null if the user has a private email on GitHub.
 * - avatarUrl: URL to the user's GitHub profile picture.
 *
 * UNIQUE CONSTRAINT on githubId:
 * Ensures one row per GitHub user. On re-login, we UPDATE the existing row
 * (username/email/avatar might have changed) instead of creating a duplicate.
 * Same pattern as PullRequestEntity's unique constraint on (owner, repo, prNumber).
 */
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "github_id", nullable = false, unique = true)
    private Long githubId;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(length = 255)
    private String email;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UserEntity() {}

    // --- Getters and Setters ---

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

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
