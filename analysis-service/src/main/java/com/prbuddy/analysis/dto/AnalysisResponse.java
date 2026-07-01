package com.prbuddy.analysis.dto;

import java.time.Instant;
import java.util.List;

/**
 * AnalysisResponse — Output DTO from PR Analysis
 *
 * WHY THIS CLASS EXISTS:
 * After the scoring engine evaluates a PR, we need to send the results
 * back to PR Service (and eventually to the Chrome Extension).
 *
 * FIELD EXPLANATIONS:
 *
 * - riskScore (0–100): A numeric score where 0 = safest, 100 = highest risk.
 *   Computed by adding points from individual rules.
 *
 * - riskLevel ("LOW" / "MEDIUM" / "HIGH"): A human-readable label derived from the score.
 *   LOW = 0–30, MEDIUM = 31–60, HIGH = 61–100.
 *
 * - summary: A one-line human-readable sentence explaining the PR's risk.
 *   Example: "Small PR with low risk and passing review conditions."
 *
 * - reasons: A list of strings explaining WHY the score is what it is.
 *   Example: ["No reviews yet (+15)", "Mergeability state is not clean: dirty (+20)"]
 *   This makes the scoring transparent — the user knows exactly what contributed.
 *
 * - analyzedAt: Timestamp when the analysis was performed.
 */
public class AnalysisResponse {

    private Integer riskScore;
    private String riskLevel;
    private String summary;
    private List<String> reasons;
    private Instant analyzedAt;

    // Default constructor
    public AnalysisResponse() {
    }

    public AnalysisResponse(Integer riskScore, String riskLevel, String summary,
                            List<String> reasons, Instant analyzedAt) {
        this.riskScore = riskScore;
        this.riskLevel = riskLevel;
        this.summary = summary;
        this.reasons = reasons;
        this.analyzedAt = analyzedAt;
    }

    // --- Getters and Setters ---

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

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }

    public Instant getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(Instant analyzedAt) {
        this.analyzedAt = analyzedAt;
    }
}
