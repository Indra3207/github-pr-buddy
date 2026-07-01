package com.prbuddy.pr.service;

import com.prbuddy.pr.client.AnalysisClient;
import com.prbuddy.pr.client.GitHubPrClient;
import com.prbuddy.pr.dto.AnalysisServiceRequest;
import com.prbuddy.pr.dto.AnalysisServiceResponse;
import com.prbuddy.pr.dto.GitHubPrResponse;
import com.prbuddy.pr.dto.GitHubReviewResponse;
import com.prbuddy.pr.dto.PrAnalysisResponse;
import com.prbuddy.pr.dto.PrAnalyzeRequest;
import com.prbuddy.pr.entity.PullRequestEntity;
import com.prbuddy.pr.mapper.PrMapper;
import com.prbuddy.pr.repository.PullRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

/**
 * PrService — Business Logic Layer
 *
 * WHY THIS CLASS EXISTS:
 * The service layer is where ALL business logic lives. It orchestrates the
 * entire flow: fetch PR from GitHub → map to entity → save to DB → return response.
 *
 * The controller NEVER touches business logic — it only receives the request,
 * delegates to this service, and returns the response.
 *
 * KEY ANNOTATIONS:
 * - @Service: Marks this as a Spring-managed service bean. Spring creates
 *   one instance and injects it wherever needed.
 *
 * - @Value("${github.api.token}"): Reads the GitHub token from application.yml.
 *   The actual value comes from an ENVIRONMENT VARIABLE (not hardcoded).
 *   In application.yml: github.api.token: ${GITHUB_TOKEN:}
 *
 * HOW DEPENDENCY INJECTION WORKS HERE:
 * Spring sees the constructor parameters and automatically provides the right beans:
 *   - GitHubPrClient → the Feign client we defined
 *   - PullRequestRepository → the JPA repository
 *   - PrMapper → our mapping component
 *
 * This is called "constructor injection" and is the recommended DI approach in Spring.
 *
 * DATA FLOW (Phase 4 — complete orchestration):
 *   1. Receive PrAnalyzeRequest (validated by controller)
 *   2. Call GitHub API via Feign client → get GitHubPrResponse
 *   3. Call GitHub Reviews API → count reviews
 *   4. Build AnalysisServiceRequest from GitHub data       ← NEW
 *   5. Call Analysis Service via Feign → get risk analysis  ← NEW
 *   6. Check if this PR exists in our DB
 *   7. If exists: update the existing row
 *   8. If new: create a new entity
 *   9. Apply analysis results (score, level, summary)       ← NEW
 *  10. Save to PostgreSQL
 *  11. Convert entity → PrAnalysisResponse
 *  12. Return to controller
 */
@Service
public class PrService {

    private static final Logger log = LoggerFactory.getLogger(PrService.class);

    private final GitHubPrClient gitHubPrClient;
    private final AnalysisClient analysisClient;
    private final PullRequestRepository pullRequestRepository;
    private final PrMapper prMapper;

    /**
     * The GitHub Personal Access Token.
     *
     * Read from application.yml as: github.api.token: ${GITHUB_TOKEN:}
     * The ${GITHUB_TOKEN:} syntax means:
     *   - Read the GITHUB_TOKEN environment variable
     *   - If it's not set, use an empty string (which will cause GitHub API to reject with 401)
     *
     * To set it:
     *   Windows:  set GITHUB_TOKEN=ghp_your_token_here
     *   PowerShell: $env:GITHUB_TOKEN="ghp_your_token_here"
     *   Linux/Mac: export GITHUB_TOKEN=ghp_your_token_here
     */
    @Value("${github.api.token}")
    private String githubToken;

    // Constructor injection — Spring provides all four dependencies automatically
    public PrService(GitHubPrClient gitHubPrClient,
                     AnalysisClient analysisClient,
                     PullRequestRepository pullRequestRepository,
                     PrMapper prMapper) {
        this.gitHubPrClient = gitHubPrClient;
        this.analysisClient = analysisClient;
        this.pullRequestRepository = pullRequestRepository;
        this.prMapper = prMapper;
    }

    /**
     * Analyzes a pull request: fetches from GitHub, normalizes, persists, and returns.
     *
     * @param request The validated request containing owner, repo, and PR number
     * @return The analysis response with normalized PR data
     */
    public PrAnalysisResponse analyzePr(PrAnalyzeRequest request) {
        String owner = request.getOwner();
        String repo = request.getRepo();
        int prNumber = request.getPrNumber();

        log.info("Analyzing PR #{} for {}/{}", prNumber, owner, repo);

        // Step 1: Build the authorization header
        String authHeader = "Bearer " + githubToken;

        // Step 2: Fetch PR data from GitHub
        log.debug("Fetching PR data from GitHub API...");
        GitHubPrResponse ghPr = gitHubPrClient.getPullRequest(owner, repo, prNumber, authHeader);
        log.debug("GitHub PR fetched: title='{}', state='{}'", ghPr.getTitle(), ghPr.getState());

        // Step 3: Fetch reviews from GitHub (separate endpoint)
        log.debug("Fetching reviews from GitHub API...");
        List<GitHubReviewResponse> reviews = gitHubPrClient.getReviews(owner, repo, prNumber, authHeader);
        int reviewCount = reviews != null ? reviews.size() : 0;
        log.debug("Found {} reviews", reviewCount);

        // Step 4: Build the analysis request from GitHub data
        AnalysisServiceRequest analysisRequest = prMapper.toAnalysisRequest(ghPr, owner, repo, reviewCount);

        // Step 5: Call Analysis Service via OpenFeign
        log.debug("Calling analysis-service for risk evaluation...");
        AnalysisServiceResponse analysisResponse = analysisClient.evaluate(analysisRequest);
        log.info("Analysis complete: score={}, level={}", analysisResponse.getRiskScore(),
                analysisResponse.getRiskLevel());

        // Step 6: Check if we've analyzed this PR before
        Optional<PullRequestEntity> existingEntity =
                pullRequestRepository.findByRepoOwnerAndRepoNameAndPrNumber(owner, repo, prNumber);

        PullRequestEntity entity;

        if (existingEntity.isPresent()) {
            // RE-ANALYZE: Update the existing row (one row per PR rule)
            log.info("PR #{} already analyzed — updating existing record", prNumber);
            entity = existingEntity.get();
            prMapper.updateEntity(entity, ghPr, reviewCount);
        } else {
            // FIRST ANALYSIS: Create a new entity
            log.info("PR #{} is new — creating record", prNumber);
            entity = prMapper.toEntity(ghPr, owner, repo, reviewCount);
        }

        // Step 7: Apply analysis results to the entity
        entity.setRiskScore(analysisResponse.getRiskScore());
        entity.setRiskLevel(analysisResponse.getRiskLevel());
        entity.setSummary(analysisResponse.getSummary());

        // Step 8: Save to PostgreSQL
        PullRequestEntity savedEntity = pullRequestRepository.save(entity);
        log.info("PR #{} saved with ID {}", prNumber, savedEntity.getId());

        // Step 9: Convert to response DTO and return
        return prMapper.toResponse(savedEntity);
    }
}
