package com.prbuddy.pr.client;

import com.prbuddy.pr.dto.AnalysisServiceRequest;
import com.prbuddy.pr.dto.AnalysisServiceResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * AnalysisClient — Feign Client for calling Analysis Service
 *
 * WHY THIS CLASS EXISTS:
 * PR Service needs to call Analysis Service's REST endpoint to get a risk
 * score and summary for a pull request. Instead of writing manual HTTP code,
 * we declare this interface and let Spring Cloud OpenFeign generate the
 * implementation at runtime.
 *
 * HOW IT WORKS:
 * 1. @FeignClient tells Spring: "Generate an HTTP client for this interface."
 * 2. The name "analysis-service" identifies this client in logs and config.
 * 3. The url reads from application.yml: analysis-service.base-url
 * 4. When PrService calls analysisClient.evaluate(request), Feign:
 *      a) Serializes the AnalysisServiceRequest to JSON
 *      b) Sends POST http://localhost:8083/api/analysis/evaluate
 *      c) Deserializes the JSON response into AnalysisServiceResponse
 *      d) Returns the object to PrService
 *
 * COMPARISON WITH GitHubPrClient:
 * - GitHubPrClient calls an EXTERNAL API (api.github.com)
 * - AnalysisClient calls an INTERNAL service (localhost:8083)
 * - Both use the exact same Feign pattern — that's the power of the abstraction.
 *   From PrService's perspective, calling GitHub and calling analysis-service
 *   look identical: just a method call on an injected interface.
 *
 * WHY url = "${analysis-service.base-url}":
 * We externalize the URL to application.yml so:
 *   - You can change it without modifying code
 *   - Different environments (dev, staging, prod) can use different URLs
 *   - Testing can point to a mock server
 *
 * WHY NO @RequestHeader HERE (unlike GitHubPrClient):
 * GitHub requires an Authorization header for every call.
 * Analysis-service is an internal service with no authentication (yet).
 * When auth is added to internal services later, we'd add headers here too.
 */
@FeignClient(
    name = "analysis-service",
    url = "${analysis-service.base-url}"
)
public interface AnalysisClient {

    /**
     * Sends PR metadata to analysis-service and receives a risk analysis.
     *
     * @param request PR metadata (title, state, diff size, review count, etc.)
     * @return Risk score, risk level, summary, and reasons
     */
    @PostMapping("/api/analysis/evaluate")
    AnalysisServiceResponse evaluate(@RequestBody AnalysisServiceRequest request);
}
