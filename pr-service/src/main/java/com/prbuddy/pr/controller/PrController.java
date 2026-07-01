package com.prbuddy.pr.controller;

import com.prbuddy.pr.dto.PrAnalysisResponse;
import com.prbuddy.pr.dto.PrAnalyzeRequest;
import com.prbuddy.pr.service.PrService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * PrController — REST API Endpoint for PR Analysis
 *
 * WHY THIS CLASS EXISTS:
 * This is the entry point for HTTP requests. When someone sends
 * POST /api/pr/analyze with a JSON body, this controller:
 *   1. Receives the request
 *   2. Validates the input (@Valid)
 *   3. Delegates to PrService (no business logic here)
 *   4. Returns the response
 *
 * KEY ANNOTATIONS:
 * - @RestController: Combines @Controller + @ResponseBody.
 *   Every method return value is automatically serialized to JSON.
 *
 * - @RequestMapping("/api/pr"): Sets the base path for ALL endpoints in this controller.
 *   This matches the gateway route: /api/pr/** → pr-service.
 *
 * - @PostMapping("/analyze"): This method handles POST /api/pr/analyze.
 *   We use POST (not GET) because analyzing a PR has side effects:
 *   it saves data to the database.
 *
 * - @Valid: Triggers Bean Validation on the request body.
 *   If any @NotBlank, @Min, etc. constraints fail, Spring returns
 *   400 Bad Request BEFORE this method even executes.
 *
 * - @RequestBody: Tells Spring to deserialize the HTTP body JSON
 *   into a PrAnalyzeRequest object.
 *
 * WHY ResponseEntity<>:
 * ResponseEntity lets us control the HTTP status code.
 * ResponseEntity.ok() returns HTTP 200 with the body.
 * Later we could use ResponseEntity.created() for 201, etc.
 *
 * IMPORTANT RULE: NO BUSINESS LOGIC HERE.
 * The controller's ONLY job is:
 *   receive → validate → delegate → respond
 * All logic lives in PrService.
 */
@RestController
@RequestMapping("/api/pr")
public class PrController {

    private static final Logger log = LoggerFactory.getLogger(PrController.class);

    private final PrService prService;

    // Constructor injection — Spring provides PrService automatically
    public PrController(PrService prService) {
        this.prService = prService;
    }

    /**
     * Analyze a GitHub Pull Request
     *
     * Endpoint: POST /api/pr/analyze
     *
     * Request body:
     * {
     *   "owner": "spring-projects",
     *   "repo": "spring-boot",
     *   "prNumber": 42
     * }
     *
     * What happens:
     *   1. Spring validates the request body (@Valid)
     *   2. PrService fetches PR data from GitHub
     *   3. PrService saves it to PostgreSQL
     *   4. Response is returned with normalized PR data
     *
     * @param request Validated request containing owner, repo, and prNumber
     * @return 200 OK with the analysis response
     */
    @PostMapping("/analyze")
    public ResponseEntity<PrAnalysisResponse> analyzePr(@Valid @RequestBody PrAnalyzeRequest request) {
        log.info("Received analyze request: {}/{} PR #{}", request.getOwner(),
                request.getRepo(), request.getPrNumber());

        PrAnalysisResponse response = prService.analyzePr(request);

        return ResponseEntity.ok(response);
    }
}
