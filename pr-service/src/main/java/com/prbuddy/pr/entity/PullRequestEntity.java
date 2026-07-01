package com.prbuddy.pr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/**
 * PullRequestEntity — JPA Entity mapped to the "pull_requests" table
 *
 * WHY THIS CLASS EXISTS:
 * This is the INTERNAL representation of a PR in our database.
 * JPA (Java Persistence API) reads this class and:
 *   1. Creates the "pull_requests" table automatically (because ddl-auto=update).
 *   2. Maps each field to a column.
 *   3. Handles INSERT/UPDATE/SELECT operations through the repository.
 *
 * KEY ANNOTATIONS:
 * - @Entity: Marks this class as a JPA entity (= a database table row).
 * - @Table: Specifies the table name and constraints.
 * - @Id + @GeneratedValue: The primary key, auto-incremented by PostgreSQL.
 * - @Column: Customizes column behavior (nullable, length, etc.).
 * - @UniqueConstraint: Ensures no two rows have the same (repoOwner, repoName, prNumber).
 *
 * DESIGN DECISIONS:
 * - We use a UNIQUE CONSTRAINT on (repoOwner, repoName, prNumber) so that
 *   re-analyzing the same PR updates the existing row instead of creating a duplicate.
 * - riskScore and riskLevel are populated by analysis-service during analysis.
 * - mergeabilityState is used instead of "checkStatus" because GitHub's mergeable_state
 *   is NOT a real CI check result — it reflects merge readiness based on reviews,
 *   conflicts, and branch protection.
 */
@Entity
@Table(
    name = "pull_requests",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_pr_identity",
            columnNames = {"repo_owner", "repo_name", "pr_number"}
        )
    }
)
public class PullRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "github_pr_id")
    private Long githubPrId;

    @Column(name = "pr_number", nullable = false)
    private Integer prNumber;

    @Column(name = "repo_owner", nullable = false)
    private String repoOwner;

    @Column(name = "repo_name", nullable = false)
    private String repoName;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 20)
    private String state;

    @Column(nullable = false)
    private Boolean merged;

    @Column(name = "review_count")
    private Integer reviewCount;

    /**
     * From GitHub's "mergeable_state" field.
     * NOT a CI check result — reflects merge readiness.
     * Values: clean, unstable, dirty, unknown, blocked, behind
     */
    @Column(name = "mergeability_state", length = 30)
    private String mergeabilityState;

    @Column(length = 100)
    private String author;

    @Column(length = 500)
    private String summary;

    /**
     * Risk score from analysis-service (0-100).
     * 0 = safest, 100 = highest risk.
     */
    @Column(name = "risk_score")
    private Integer riskScore;

    /**
     * Risk level from analysis-service.
     * Derived from riskScore: LOW (0-30), MEDIUM (31-60), HIGH (61-100).
     * Stored separately so we don't duplicate the threshold logic.
     */
    @Column(name = "risk_level", length = 10)
    private String riskLevel;

    // --- Timestamps ---

    /** When the PR was created on GitHub */
    @Column(name = "created_at")
    private Instant createdAt;

    /** When the PR was last updated on GitHub */
    @Column(name = "updated_at")
    private Instant updatedAt;

    /** When the PR was merged on GitHub (null if not merged) */
    @Column(name = "merged_at")
    private Instant mergedAt;

    /** When OUR system analyzed this PR */
    @Column(name = "analyzed_at")
    private Instant analyzedAt;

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
