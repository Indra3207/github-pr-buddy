package com.prbuddy.pr.mapper;

import com.prbuddy.pr.dto.AnalysisServiceRequest;
import com.prbuddy.pr.dto.GitHubPrResponse;
import com.prbuddy.pr.dto.PrAnalysisResponse;
import com.prbuddy.pr.entity.PullRequestEntity;
import org.springframework.stereotype.Component;
import java.time.Instant;

/**
 * PrMapper — Converts data between layers
 *
 * WHY THIS CLASS EXISTS:
 * Each layer of the application uses a different data shape:
 *   - GitHub API → GitHubPrResponse (external shape, snake_case fields)
 *   - Database   → PullRequestEntity (internal shape, JPA annotations)
 *   - API output → PrAnalysisResponse (external shape, clean for callers)
 *
 * The mapper sits between these layers and handles the conversion.
 * This keeps each layer independent — changes in GitHub's API don't
 * affect your database schema, and database changes don't affect your API.
 *
 * WHY @Component:
 * This annotation tells Spring: "Create a single instance of this class
 * and make it available for dependency injection." The service class
 * can then use @Autowired (or constructor injection) to get this mapper.
 *
 * WHY NOT USE MapStruct OR MODEL MAPPER:
 * For a project with a few entities, manual mapping is simpler and
 * more explicit. You can see exactly what maps to what. Libraries
 * like MapStruct are better when you have dozens of entities.
 *
 * PHASE 4 ADDITION:
 * Added toAnalysisRequest() to convert GitHub data into the DTO
 * that gets sent to analysis-service via OpenFeign.
 */
@Component
public class PrMapper {

    /**
     * Converts a GitHub API response into our internal database entity.
     *
     * @param ghPr        The PR data from GitHub
     * @param repoOwner   Repository owner (from the request, not from GitHub's response)
     * @param repoName    Repository name (from the request)
     * @param reviewCount Number of reviews (from the separate reviews API call)
     * @return A new PullRequestEntity ready to be saved
     */
    public PullRequestEntity toEntity(GitHubPrResponse ghPr, String repoOwner,
                                       String repoName, int reviewCount) {
        PullRequestEntity entity = new PullRequestEntity();

        entity.setGithubPrId(ghPr.getId());
        entity.setPrNumber(ghPr.getNumber());
        entity.setRepoOwner(repoOwner);
        entity.setRepoName(repoName);
        entity.setTitle(ghPr.getTitle());
        entity.setState(ghPr.getState());
        entity.setMerged(ghPr.getMerged() != null ? ghPr.getMerged() : false);
        entity.setReviewCount(reviewCount);
        entity.setMergeabilityState(ghPr.getMergeableState());
        entity.setAuthor(ghPr.getUser() != null ? ghPr.getUser().getLogin() : "unknown");

        // riskScore, riskLevel, and summary are set by PrService
        // after calling analysis-service

        // Timestamps from GitHub
        entity.setCreatedAt(ghPr.getCreatedAt());
        entity.setUpdatedAt(ghPr.getUpdatedAt());
        entity.setMergedAt(ghPr.getMergedAt());

        // Our own timestamp: when we analyzed this PR
        entity.setAnalyzedAt(Instant.now());

        return entity;
    }

    /**
     * Updates an EXISTING entity with fresh data from GitHub.
     * Used for the "update on re-analyze" pattern (one row per PR).
     *
     * WHY A SEPARATE METHOD:
     * When re-analyzing, we want to keep the existing database ID
     * but refresh all the data. This method modifies the entity in place.
     *
     * @param entity      The existing entity from the database
     * @param ghPr        Fresh PR data from GitHub
     * @param reviewCount Updated review count
     */
    public void updateEntity(PullRequestEntity entity, GitHubPrResponse ghPr,
                              int reviewCount) {
        entity.setGithubPrId(ghPr.getId());
        entity.setTitle(ghPr.getTitle());
        entity.setState(ghPr.getState());
        entity.setMerged(ghPr.getMerged() != null ? ghPr.getMerged() : false);
        entity.setReviewCount(reviewCount);
        entity.setMergeabilityState(ghPr.getMergeableState());
        entity.setAuthor(ghPr.getUser() != null ? ghPr.getUser().getLogin() : "unknown");

        // riskScore, riskLevel, and summary are refreshed by PrService
        // after calling analysis-service

        entity.setCreatedAt(ghPr.getCreatedAt());
        entity.setUpdatedAt(ghPr.getUpdatedAt());
        entity.setMergedAt(ghPr.getMergedAt());
        entity.setAnalyzedAt(Instant.now());
    }

    /**
     * Converts a database entity into the API response DTO.
     *
     * @param entity The saved entity
     * @return A clean response object for the caller
     */
    public PrAnalysisResponse toResponse(PullRequestEntity entity) {
        PrAnalysisResponse response = new PrAnalysisResponse();

        response.setId(entity.getId());
        response.setGithubPrId(entity.getGithubPrId());
        response.setPrNumber(entity.getPrNumber());
        response.setRepoOwner(entity.getRepoOwner());
        response.setRepoName(entity.getRepoName());
        response.setTitle(entity.getTitle());
        response.setState(entity.getState());
        response.setMerged(entity.getMerged());
        response.setReviewCount(entity.getReviewCount());
        response.setMergeabilityState(entity.getMergeabilityState());
        response.setAuthor(entity.getAuthor());
        response.setSummary(entity.getSummary());
        response.setRiskScore(entity.getRiskScore());
        response.setRiskLevel(entity.getRiskLevel());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());
        response.setMergedAt(entity.getMergedAt());
        response.setAnalyzedAt(entity.getAnalyzedAt());

        return response;
    }

    /**
     * Converts GitHub PR data into the request DTO for analysis-service.
     *
     * WHY THIS METHOD EXISTS:
     * Analysis-service needs PR metadata (title, state, diff size, etc.) to
     * compute a risk score. This method collects data from multiple sources:
     *   - GitHubPrResponse → title, state, mergeableState, changedFiles, additions, deletions
     *   - User's request   → owner, repo, prNumber
     *   - Reviews list      → reviewCount
     *   - User object       → author
     *
     * @param ghPr        The PR data from GitHub
     * @param repoOwner   Repository owner (from the user's request)
     * @param repoName    Repository name (from the user's request)
     * @param reviewCount Number of reviews (from the separate reviews API call)
     * @return A request DTO ready to send to analysis-service
     */
    public AnalysisServiceRequest toAnalysisRequest(GitHubPrResponse ghPr, String repoOwner,
                                                     String repoName, int reviewCount) {
        AnalysisServiceRequest request = new AnalysisServiceRequest();

        request.setPrNumber(ghPr.getNumber());
        request.setRepoOwner(repoOwner);
        request.setRepoName(repoName);
        request.setTitle(ghPr.getTitle());
        request.setState(ghPr.getState());
        request.setReviewCount(reviewCount);
        request.setMergeabilityState(ghPr.getMergeableState());
        request.setChangedFiles(ghPr.getChangedFiles());
        request.setAdditions(ghPr.getAdditions());
        request.setDeletions(ghPr.getDeletions());
        request.setAuthor(ghPr.getUser() != null ? ghPr.getUser().getLogin() : "unknown");

        return request;
    }
}
