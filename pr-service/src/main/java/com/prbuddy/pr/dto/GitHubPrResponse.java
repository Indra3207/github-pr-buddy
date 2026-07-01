package com.prbuddy.pr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * GitHub PR Response — Maps the JSON from GitHub's REST API
 *
 * WHY THIS CLASS EXISTS:
 * When we call GitHub's API (GET /repos/{owner}/{repo}/pulls/{pull_number}),
 * it returns a large JSON object with 100+ fields. We don't need all of them.
 *
 * This class tells Jackson (the JSON library): "Only map these specific fields
 * from the JSON into Java fields. Ignore everything else."
 *
 * KEY ANNOTATIONS:
 * - @JsonIgnoreProperties(ignoreUnknown = true)
 *   Tells Jackson: "If the JSON has fields not defined in this class, ignore them
 *   instead of throwing an error." This is CRITICAL because GitHub's response has
 *   dozens of fields we don't care about.
 *
 * - @JsonProperty("snake_case_name")
 *   Maps a JSON field name (GitHub uses snake_case) to a Java field name (we use camelCase).
 *   Example: JSON "created_at" → Java "createdAt"
 *
 * WHY A NESTED User CLASS:
 * GitHub returns the PR author as a nested object: { "user": { "login": "octocat" } }
 * We need a small inner class to capture just the "login" field.
 *
 * GITHUB API REFERENCE:
 * GET /repos/{owner}/{repo}/pulls/{pull_number}
 * Docs: https://docs.github.com/en/rest/pulls/pulls#get-a-pull-request
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GitHubPrResponse {

    // GitHub's internal unique ID for this pull request
    private Long id;

    // The PR number (e.g., #42) — NOT the same as the internal ID
    private Integer number;

    // PR title: e.g., "Fix: Improve startup performance"
    private String title;

    // PR state: "open" or "closed"
    private String state;

    // Whether the PR has been merged
    private Boolean merged;

    // The PR author — nested object, we only need the "login" field
    private User user;

    /**
     * Mergeable state — reflects whether the PR can be merged.
     *
     * IMPORTANT: This is NOT a CI check result. It's GitHub's assessment based on:
     *   - merge conflicts
     *   - required reviews
     *   - branch protection rules
     *
     * Possible values: "clean", "unstable", "dirty", "unknown", "blocked", "behind"
     *
     * We store this as "mergeabilityState" in our internal model to avoid
     * confusion with real CI check results.
     */
    @JsonProperty("mergeable_state")
    private String mergeableState;

    @JsonProperty("created_at")
    private Instant createdAt;

    @JsonProperty("updated_at")
    private Instant updatedAt;

    @JsonProperty("merged_at")
    private Instant mergedAt;

    /**
     * Number of files changed in this PR.
     * GitHub returns this as "changed_files" in the PR response.
     * Used by analysis-service to assess blast radius.
     */
    @JsonProperty("changed_files")
    private Integer changedFiles;

    /**
     * Number of lines added in this PR.
     * Used with deletions to calculate total diff size for risk scoring.
     */
    private Integer additions;

    /**
     * Number of lines deleted in this PR.
     * Used with additions to calculate total diff size for risk scoring.
     */
    private Integer deletions;

    // --- Nested class for the "user" object ---

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class User {
        private String login;

        public String getLogin() {
            return login;
        }

        public void setLogin(String login) {
            this.login = login;
        }
    }

    // --- Getters and Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getNumber() {
        return number;
    }

    public void setNumber(Integer number) {
        this.number = number;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public Boolean getMerged() {
        return merged;
    }

    public void setMerged(Boolean merged) {
        this.merged = merged;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getMergeableState() {
        return mergeableState;
    }

    public void setMergeableState(String mergeableState) {
        this.mergeableState = mergeableState;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Instant getMergedAt() {
        return mergedAt;
    }

    public void setMergedAt(Instant mergedAt) {
        this.mergedAt = mergedAt;
    }

    public Integer getChangedFiles() {
        return changedFiles;
    }

    public void setChangedFiles(Integer changedFiles) {
        this.changedFiles = changedFiles;
    }

    public Integer getAdditions() {
        return additions;
    }

    public void setAdditions(Integer additions) {
        this.additions = additions;
    }

    public Integer getDeletions() {
        return deletions;
    }

    public void setDeletions(Integer deletions) {
        this.deletions = deletions;
    }
}
