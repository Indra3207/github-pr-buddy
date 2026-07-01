package com.prbuddy.auth.dto;

/**
 * AuthResponse — Returned to the caller after successful login
 *
 * Contains the JWT token that the Chrome Extension stores and sends
 * with every subsequent request as: Authorization: Bearer <token>
 */
public class AuthResponse {

    private String token;
    private String username;

    public AuthResponse() {}

    public AuthResponse(String token, String username) {
        this.token = token;
        this.username = username;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
}
