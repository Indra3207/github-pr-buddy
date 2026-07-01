package com.prbuddy.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * GitHubTokenResponse — Maps GitHub's OAuth token exchange response
 *
 * When we POST to https://github.com/login/oauth/access_token,
 * GitHub returns JSON like:
 * {
 *   "access_token": "gho_xxxxx",
 *   "token_type": "bearer",
 *   "scope": "read:user,user:email"
 * }
 *
 * We only need the access_token to fetch the user's profile.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GitHubTokenResponse {

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("token_type")
    private String tokenType;

    private String scope;

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
}
