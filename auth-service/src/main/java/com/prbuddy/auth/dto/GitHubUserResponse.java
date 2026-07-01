package com.prbuddy.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * GitHubUserResponse — Maps GitHub's user profile API response
 *
 * When we GET https://api.github.com/user with the access token,
 * GitHub returns a large JSON object. We only capture what we need:
 *   - id: GitHub's unique numeric ID (never changes, used as our natural key)
 *   - login: GitHub username (e.g., "octocat")
 *   - email: Can be null if the user's email is private
 *   - avatar_url: URL to the profile picture
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GitHubUserResponse {

    private Long id;

    private String login;

    private String email;

    @JsonProperty("avatar_url")
    private String avatarUrl;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
}
