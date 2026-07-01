package com.prbuddy.pr.dto;

/**
 * AnalysisServiceRequest — PR Service's own DTO for calling Analysis Service
 *
 * WHY THIS CLASS EXISTS:
 * When PR Service calls Analysis Service's POST /api/analysis/evaluate endpoint,
 * it needs to send a JSON body. This class defines the shape of that JSON.
 *
 * WHY NOT IMPORT AnalysisRequest FROM ANALYSIS-SERVICE'S MODULE:
 * In microservices, each service owns its own data contracts. If we imported
 * the DTO from analysis-service's module, we'd create a compile-time dependency
 * between the two modules. Then any change to analysis-service's internal
 * DTO would force pr-service to recompile — that defeats the purpose of
 * having separate microservices.
 *
 * Instead, each service has its OWN copy of the contract. The two copies
 * must have the same JSON field names (that's the contract), but they're
 * separate Java classes in separate modules.
 *
 * WHY NO VALIDATION ANNOTATIONS HERE:
 * Validation (@NotBlank, @NotNull) is the RECEIVER's job, not the sender's.
 * Analysis-service validates incoming requests using its own AnalysisRequest class.
 * PR Service doesn't need validation here — it's building the request from
 * data it already has (GitHub PR data + request metadata).
 *
 * FIELD MAPPING (where each value comes from):
 *   prNumber         → from the user's original PrAnalyzeRequest
 *   repoOwner        → from the user's original PrAnalyzeRequest
 *   repoName         → from the user's original PrAnalyzeRequest
 *   title            → from GitHubPrResponse.getTitle()
 *   state            → from GitHubPrResponse.getState()
 *   reviewCount      → from the count of GitHubReviewResponse list
 *   mergeabilityState → from GitHubPrResponse.getMergeableState()
 *   changedFiles     → from GitHubPrResponse.getChangedFiles()
 *   additions        → from GitHubPrResponse.getAdditions()
 *   deletions        → from GitHubPrResponse.getDeletions()
 *   author           → from GitHubPrResponse.getUser().getLogin()
 */
public class AnalysisServiceRequest {

    private Integer prNumber;
    private String repoOwner;
    private String repoName;
    private String title;
    private String state;
    private Integer reviewCount;
    private String mergeabilityState;
    private Integer changedFiles;
    private Integer additions;
    private Integer deletions;
    private String author;

    // Default constructor for Jackson serialization
    public AnalysisServiceRequest() {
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
