package com.prbuddy.pr.client;

import com.prbuddy.pr.dto.GitHubPrResponse;
import com.prbuddy.pr.dto.GitHubReviewResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import java.util.List;

/**
 * GitHubPrClient — Feign Client for GitHub REST API
 *
 * WHY THIS CLASS EXISTS:
 * We need to call GitHub's API to fetch PR data. Instead of writing
 * boilerplate HTTP code (build URL, set headers, parse response),
 * Feign lets us define the API call as a simple Java interface.
 *
 * HOW IT WORKS:
 * 1. We declare this interface with @FeignClient.
 * 2. Spring Cloud OpenFeign generates an implementation class at runtime.
 * 3. When we call gitHubPrClient.getPullRequest("spring-projects", "spring-boot", 42, token),
 *    Feign automatically:
 *      - Builds the URL: https://api.github.com/repos/spring-projects/spring-boot/pulls/42
 *      - Adds the Authorization header with our token
 *      - Sends a GET request
 *      - Parses the JSON response into a GitHubPrResponse object
 *
 * WHY "url" IN @FeignClient:
 * The "url" parameter specifies the base URL. We use ${github.api.base-url}
 * which reads from application.yml. This means:
 *   - You can change the URL without modifying code.
 *   - You can use a mock server for testing.
 *
 * WHY @RequestHeader FOR AUTHORIZATION:
 * GitHub's API requires authentication for higher rate limits (5000/hour vs 60/hour).
 * We pass the token as a method parameter so the SERVICE layer controls it.
 * The token itself comes from an environment variable (not hardcoded).
 *
 * GITHUB API ENDPOINTS:
 * - GET /repos/{owner}/{repo}/pulls/{pull_number}  → PR details
 * - GET /repos/{owner}/{repo}/pulls/{pull_number}/reviews → PR reviews
 */
@FeignClient(
    name = "github-api",
    url = "${github.api.base-url}"
)
public interface GitHubPrClient {

    /**
     * Fetch a single pull request from GitHub.
     *
     * @param owner   Repository owner (e.g., "spring-projects")
     * @param repo    Repository name (e.g., "spring-boot")
     * @param prNumber Pull request number (e.g., 42)
     * @param authHeader Authorization header value: "Bearer <token>"
     * @return Parsed PR data from GitHub
     */
    @GetMapping("/repos/{owner}/{repo}/pulls/{prNumber}")
    GitHubPrResponse getPullRequest(
            @PathVariable("owner") String owner,
            @PathVariable("repo") String repo,
            @PathVariable("prNumber") int prNumber,
            @RequestHeader("Authorization") String authHeader
    );

    /**
     * Fetch all reviews for a pull request.
     * We use this to count how many reviews the PR has received.
     *
     * @param owner   Repository owner
     * @param repo    Repository name
     * @param prNumber Pull request number
     * @param authHeader Authorization header value: "Bearer <token>"
     * @return List of reviews (we count the size)
     */
    @GetMapping("/repos/{owner}/{repo}/pulls/{prNumber}/reviews")
    List<GitHubReviewResponse> getReviews(
            @PathVariable("owner") String owner,
            @PathVariable("repo") String repo,
            @PathVariable("prNumber") int prNumber,
            @RequestHeader("Authorization") String authHeader
    );
}
