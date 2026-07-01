package com.prbuddy.pr.dto;

import java.time.Instant;

/**
 * Response DTO for PR Analysis
 *
 * WHY THIS CLASS EXISTS:
 * After we fetch PR data from GitHub, normalize it, and save it to the database,
 * we need to send a clean response back to the caller (Chrome Extension or Postman).
 *
 * This DTO defines the EXACT shape of that response JSON.
 *
 * WHY NOT RETURN THE ENTITY DIRECTLY:
 * - Entities are tied to the database schema. If we change a column name, the API response changes too.
 * - DTOs let us control exactly what the caller sees — no internal fields leak out.
 * - This is a core Spring Boot best practice: entities stay internal, DTOs face the outside.
 *
 * FIELD EXPLANATIONS:
 * - mergeabilityState: This comes from GitHub's "mergeable_state" field.
 *   It's NOT a real CI check result — it reflects whether the PR can be merged
 *   based on reviews, conflicts, and branch protection rules.
 *   Values: "clean", "unstable", "dirty", "unknown", "blocked", "behind"
 *
 * - riskScore: Numeric risk score (0-100) computed by analysis-service.
 *
 * - riskLevel: "LOW" (0-30), "MEDIUM" (31-60), or "HIGH" (61-100).
 *
 * - summary: One-line human-readable summary from analysis-service.
 */
public class PrAnalysisResponse {

    private Long id;
    private Long githubPrId;
    private Integer prNumber;
    private String repoOwner;
    private String repoName;
    private String title;
    private String state;
    private Boolean merged;
    private Integer reviewCount;
    private String mergeabilityState;
    private String author;
    private String summary;
    private Integer riskScore;
    private String riskLevel;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant mergedAt;
    private Instant analyzedAt;

    // Default constructor
    public PrAnalysisResponse() {
    }

    // --- Getters and Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGithubPrId() {
        return githubPrId;
    }

    public void setGithubPrId(Long githubPrId) {
        this.githubPrId = githubPrId;
    }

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

    public Boolean getMerged() {
        return merged;
    }

    public void setMerged(Boolean merged) {
        this.merged = merged;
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

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public Integer getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Integer riskScore) {
        this.riskScore = riskScore;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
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

    public Instant getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(Instant analyzedAt) {
        this.analyzedAt = analyzedAt;
    }
}
