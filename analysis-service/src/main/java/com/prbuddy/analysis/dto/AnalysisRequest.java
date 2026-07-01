package com.prbuddy.analysis.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * AnalysisRequest — Input DTO for PR Analysis
 *
 * WHY THIS CLASS EXISTS:
 * When PR Service calls POST /api/analysis/evaluate, it sends this JSON body.
 * This class defines the shape of that input and validates it.
 *
 * DESIGN DECISIONS:
 * - prNumber, repoOwner, repoName, title, state are REQUIRED (@NotNull/@NotBlank)
 *   because the scorer needs them to produce a meaningful result.
 *
 * - changedFiles, additions, deletions are OPTIONAL (nullable).
 *   GitHub's API always returns these, but we make them optional so the
 *   analysis endpoint works even if the caller doesn't provide them.
 *   When they're null, the scorer simply skips the size-related rules.
 *
 * - reviewCount defaults to 0 if not provided (a PR with no reviews is common).
 *
 * - mergeabilityState is optional because GitHub sometimes returns null for it.
 *
 * WHY NOT REUSE PR SERVICE'S DTOs:
 * Analysis-service is a separate module. Sharing DTOs across modules would
 * create a dependency between them. In microservices, each service owns its
 * own data contracts. If PR Service changes its internal DTOs, analysis-service
 * shouldn't break.
 */
public class AnalysisRequest {

    @NotNull(message = "prNumber is required")
    @Min(value = 1, message = "prNumber must be at least 1")
    private Integer prNumber;

    @NotBlank(message = "repoOwner is required")
    private String repoOwner;

    @NotBlank(message = "repoName is required")
    private String repoName;

    @NotBlank(message = "title is required")
    private String title;

    @NotBlank(message = "state is required")
    private String state;

    // Optional — scorer skips review rule if null, defaults to 0
    private Integer reviewCount;

    // Optional — scorer skips mergeability rule if null
    private String mergeabilityState;

    // Optional — scorer skips file count rule if null
    private Integer changedFiles;

    // Optional — scorer skips diff size rule if null
    private Integer additions;

    // Optional — scorer skips diff size rule if null
    private Integer deletions;

    // Optional — used in summary text
    private String author;

    // Default constructor for Jackson
    public AnalysisRequest() {
    }

    // --- Getters and Setters ---

    public Integer getPrNumber() {
        return prNumber;
    }

    public void setPrNumber(Integer prNumber) {
        this.prNumber = prNumber;
    }

    public String getRepoOwner() {
        return repoOwner;
    }

    public void setRepoOwner(String repoOwner) {
        this.repoOwner = repoOwner;
    }

    public String getRepoName() {
        return repoName;
    }

    public void setRepoName(String repoName) {
        this.repoName = repoName;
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

    public Integer getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }

    public String getMergeabilityState() {
        return mergeabilityState;
    }

    public void setMergeabilityState(String mergeabilityState) {
        this.mergeabilityState = mergeabilityState;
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

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }
}
