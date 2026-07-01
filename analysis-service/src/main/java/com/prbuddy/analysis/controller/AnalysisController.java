package com.prbuddy.analysis.controller;

import com.prbuddy.analysis.dto.AnalysisRequest;
import com.prbuddy.analysis.dto.AnalysisResponse;
import com.prbuddy.analysis.service.AnalysisService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AnalysisController — REST Endpoint for PR Risk Analysis
 *
 * WHY THIS CLASS EXISTS:
 * This is the HTTP entry point for the analysis service.
 * PR Service will call this endpoint (via OpenFeign in Phase 4) to get
 * a risk score, risk level, and summary for a pull request.
 *
 * ENDPOINT: POST /api/analysis/evaluate
 *
 * WHY THIS PATH:
 * - The API Gateway routes /api/analysis/** to this service (port 8083).
 * - Using /api/analysis/evaluate is descriptive and matches the action.
 * - PR Service's Feign client will target exactly this path.
 *
 * SAME PATTERNS AS PR SERVICE'S CONTROLLER:
 * - @RestController: JSON in/out
 * - @Valid: Triggers bean validation on request
 * - @RequestBody: Deserializes JSON to AnalysisRequest
 * - ResponseEntity: Controls HTTP status code
 * - No business logic: just receive → validate → delegate → respond
 */
@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private static final Logger log = LoggerFactory.getLogger(AnalysisController.class);

    private final AnalysisService analysisService;

    // Constructor injection
    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    /**
     * Evaluate a pull request and return a risk analysis.
     *
     * Request body:
     * {
     *   "prNumber": 42,
     *   "repoOwner": "spring-projects",
     *   "repoName": "spring-boot",
     *   "title": "Fix: Improve auth token validation",
     *   "state": "open",
     *   "reviewCount": 0,
     *   "mergeabilityState": "dirty",
     *   "changedFiles": 15,
     *   "additions": 320,
     *   "deletions": 180,
     *   "author": "developer123"
     * }
     *
     * Response:
     * {
     *   "riskScore": 65,
     *   "riskLevel": "HIGH",
     *   "summary": "Large PR touching sensitive areas with high risk and no reviews.",
     *   "reasons": [...],
     *   "analyzedAt": "2026-05-21T13:00:00Z"
     * }
     *
     * @param request Validated PR metadata
     * @return 200 OK with analysis result
     */
    @PostMapping("/evaluate")
    public ResponseEntity<AnalysisResponse> evaluate(@Valid @RequestBody AnalysisRequest request) {
        log.info("Received analysis request for PR #{} in {}/{}",
                request.getPrNumber(), request.getRepoOwner(), request.getRepoName());

        AnalysisResponse response = analysisService.evaluate(request);

        return ResponseEntity.ok(response);
    }
}
