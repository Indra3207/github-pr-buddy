package com.prbuddy.analysis.service;

import com.prbuddy.analysis.dto.AnalysisRequest;
import org.springframework.stereotype.Component;

/**
 * SummaryBuilder — Generates Human-Readable PR Summaries
 *
 * WHY THIS CLASS EXISTS:
 * The risk score tells you "how risky" but not "why in plain English."
 * This class generates a one-line sentence that a developer can glance at
 * and immediately understand what's going on with the PR.
 *
 * WHY SEPARATE FROM RiskScorer:
 * - RiskScorer deals with NUMBERS (scoring rules, point values).
 * - SummaryBuilder deals with TEXT (sentence construction).
 * - Mixing them would make both harder to maintain and test.
 * - If you want to change how summaries sound, you edit only this file.
 *
 * SUMMARY FORMAT:
 * "[Size] PR [sensitivity] with [risk level] risk [review status]."
 *
 * Examples:
 * - "Small PR with low risk and passing review conditions."
 * - "Large PR touching sensitive areas with high risk and no reviews."
 * - "Medium PR with medium risk and pending reviews."
 */
@Component
public class SummaryBuilder {

    /**
     * Builds a human-readable one-line summary for a PR.
     *
     * @param request   The PR metadata
     * @param riskLevel The computed risk level ("LOW", "MEDIUM", "HIGH")
     * @return A one-line summary sentence
     */
    public String buildSummary(AnalysisRequest request, String riskLevel) {
        StringBuilder sb = new StringBuilder();

        // Part 1: Size descriptor
        sb.append(describeSize(request));
        sb.append(" PR");

        // Part 2: Sensitivity (only if detected)
        if (isSensitive(request.getTitle())) {
            sb.append(" touching sensitive areas");
        }

        // Part 3: Risk level
        sb.append(" with ").append(riskLevel.toLowerCase()).append(" risk");

        // Part 4: Review status
        sb.append(describeReviewStatus(request.getReviewCount()));

        sb.append(".");

        return sb.toString();
    }

    /**
     * Describes the PR size based on diff lines and file count.
     * Returns "Small", "Medium", or "Large".
     */
    private String describeSize(AnalysisRequest request) {
        int totalLines = 0;
        if (request.getAdditions() != null) {
            totalLines += request.getAdditions();
        }
        if (request.getDeletions() != null) {
            totalLines += request.getDeletions();
        }

        Integer changedFiles = request.getChangedFiles();

        // If we have no size data, default to "Unknown-size"
        if (totalLines == 0 && changedFiles == null) {
            return "Unknown-size";
        }

        if (totalLines > 500 || (changedFiles != null && changedFiles > 10)) {
            return "Large";
        } else if (totalLines > 100 || (changedFiles != null && changedFiles > 5)) {
            return "Medium";
        } else {
            return "Small";
        }
    }

    /**
     * Checks if the PR title contains sensitive keywords.
     */
    private boolean isSensitive(String title) {
        if (title == null || title.isBlank()) {
            return false;
        }

        String lower = title.toLowerCase();
        String[] keywords = {"auth", "security", "password", "secret", "token",
                "migration", "database", "schema", "permission", "credential"};

        for (String keyword : keywords) {
            if (lower.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Describes the review status in human-readable form.
     */
    private String describeReviewStatus(Integer reviewCount) {
        int count = (reviewCount != null) ? reviewCount : 0;

        if (count == 0) {
            return " and no reviews";
        } else if (count == 1) {
            return " and 1 review";
        } else {
            return " and " + count + " reviews";
        }
    }
}
