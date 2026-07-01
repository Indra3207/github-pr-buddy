package com.prbuddy.analysis.service;

import com.prbuddy.analysis.dto.AnalysisRequest;
import com.prbuddy.analysis.dto.AnalysisResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.time.Instant;

/**
 * AnalysisService — Business Logic Orchestrator
 *
 * WHY THIS CLASS EXISTS:
 * This is the central coordinator of the analysis flow. It:
 *   1. Receives validated PR metadata from the controller.
 *   2. Calls RiskScorer to get a score + reasons.
 *   3. Converts the score into a risk level.
 *   4. Calls SummaryBuilder to generate a human-readable summary.
 *   5. Assembles the AnalysisResponse and returns it.
 *
 * WHY NOT PUT THIS LOGIC DIRECTLY IN THE CONTROLLER:
 * - Controllers should ONLY handle HTTP concerns (receive, validate, respond).
 * - Business logic belongs in the service layer.
 * - This makes the logic reusable: if we later add a batch analysis endpoint
 *   or a scheduled analysis job, they can call this same service.
 *
 * SEPARATION OF CONCERNS:
 * - AnalysisService = orchestrator (coordinates scoring + summary)
 * - RiskScorer = scoring engine (computes numbers)
 * - SummaryBuilder = text generator (creates sentences)
 *
 * Each class has ONE responsibility. This is the "S" in SOLID principles.
 *
 * DEPENDENCY INJECTION:
 * Spring automatically provides RiskScorer and SummaryBuilder via constructor injection.
 * We don't create them with "new" — Spring manages their lifecycle.
 */
@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private final RiskScorer riskScorer;
    private final SummaryBuilder summaryBuilder;

    // Constructor injection — Spring provides both dependencies
    public AnalysisService(RiskScorer riskScorer, SummaryBuilder summaryBuilder) {
        this.riskScorer = riskScorer;
        this.summaryBuilder = summaryBuilder;
    }

    /**
     * Evaluates a PR and returns a complete analysis result.
     *
     * DATA FLOW:
     *   request → riskScorer.score() → score + reasons
     *   score → riskScorer.toRiskLevel() → riskLevel
     *   request + riskLevel → summaryBuilder.buildSummary() → summary
     *   All of the above → AnalysisResponse
     *
     * @param request Validated PR metadata
     * @return Complete analysis with score, level, summary, and reasons
     */
    public AnalysisResponse evaluate(AnalysisRequest request) {
        log.info("Evaluating PR #{} for {}/{}", request.getPrNumber(),
                request.getRepoOwner(), request.getRepoName());

        // Step 1: Score the PR
        RiskScorer.ScoringResult result = riskScorer.score(request);
        int score = result.getScore();
        log.debug("Risk score: {}", score);

        // Step 2: Determine risk level from score
        String riskLevel = riskScorer.toRiskLevel(score);
        log.debug("Risk level: {}", riskLevel);

        // Step 3: Build human-readable summary
        String summary = summaryBuilder.buildSummary(request, riskLevel);
        log.debug("Summary: {}", summary);

        // Step 4: Assemble response
        AnalysisResponse response = new AnalysisResponse(
                score,
                riskLevel,
                summary,
                result.getReasons(),
                Instant.now()
        );

        log.info("Analysis complete for PR #{}: score={}, level={}",
                request.getPrNumber(), score, riskLevel);

        return response;
    }
}
