package com.prbuddy.pr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * GitHub Review Response — Maps a single review from GitHub's Reviews API
 *
 * WHY THIS CLASS EXISTS:
 * GitHub's "Get a pull request" endpoint does NOT include review count.
 * To get reviews, we call a separate endpoint:
 *   GET /repos/{owner}/{repo}/pulls/{pull_number}/reviews
 *
 * This returns a JSON array of review objects. Each object has fields like
 * "id", "user", "body", "state", etc.
 *
 * We only need the "state" field to count meaningful reviews.
 *
 * REVIEW STATES:
 * - "APPROVED"           → Reviewer approved the PR
 * - "CHANGES_REQUESTED"  → Reviewer asked for changes
 * - "COMMENTED"          → Reviewer left a comment (not a formal review)
 * - "DISMISSED"          → Review was dismissed
 * - "PENDING"            → Review is not yet submitted
 *
 * We count all reviews (any state) to give the user a sense of review activity.
 * The count is simply the size of the returned list.
 *
 * GITHUB API REFERENCE:
 * GET /repos/{owner}/{repo}/pulls/{pull_number}/reviews
 * Docs: https://docs.github.com/en/rest/pulls/reviews#list-reviews-for-a-pull-request
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GitHubReviewResponse {

    private Long id;

    // Review state: APPROVED, CHANGES_REQUESTED, COMMENTED, DISMISSED, PENDING
    private String state;

    @JsonProperty("submitted_at")
    private String submittedAt;

    // --- Getters and Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }
}
