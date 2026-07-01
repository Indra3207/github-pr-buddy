package com.prbuddy.pr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;

/**
 * AnalysisServiceResponse — PR Service's own DTO for receiving Analysis Service results
 *
 * WHY THIS CLASS EXISTS:
 * When Analysis Service responds to our Feign call, the JSON is deserialized
 * into this class. This is PR Service's OWN copy of the contract.
 *
 * @JsonIgnoreProperties(ignoreUnknown = true):
 * If analysis-service adds new fields in the future, Jackson silently ignores
 * them instead of crashing. This makes our Feign client forward-compatible.
 *
 * WHICH FIELDS WE USE:
 *   - riskScore  → stored in PullRequestEntity.riskScore
 *   - riskLevel  → stored in PullRequestEntity.riskLevel
 *   - summary    → stored in PullRequestEntity.summary
 *   - reasons    → NOT persisted (available only in the immediate API response)
 *   - analyzedAt → NOT stored (we use our own analyzedAt timestamp)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalysisServiceResponse {

    private Integer riskScore;
    private String riskLevel;
    private String summary;
    private List<String> reasons;
    private Instant analyzedAt;

    public AnalysisServiceResponse() {
    }

    public Integer getRiskScore() { return riskScore; }
    public void setRiskScore(Integer riskScore) { this.riskScore = riskScore; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public List<String> getReasons() { return reasons; }
    public void setReasons(List<String> reasons) { this.reasons = reasons; }

    public Instant getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Instant analyzedAt) { this.analyzedAt = analyzedAt; }
}
