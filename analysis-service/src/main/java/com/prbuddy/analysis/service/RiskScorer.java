package com.prbuddy.analysis.service;

import com.prbuddy.analysis.dto.AnalysisRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * RiskScorer — Rule-Based PR Risk Scoring Engine
 *
 * WHY THIS CLASS EXISTS:
 * This is the CORE INTELLIGENCE of the analysis service.
 * It takes PR metadata and produces a numeric risk score (0–100)
 * plus a list of reasons explaining the score.
 *
 * DESIGN PRINCIPLES:
 * 1. ADDITIVE: Each rule independently adds points. Rules don't interact.
 * 2. DETERMINISTIC: Same input → same output. Always. No randomness.
 * 3. EXPLAINABLE: Every point added comes with a human-readable reason.
 * 4. EXTENSIBLE: Adding a new rule = adding one method call. No rework.
 * 5. GRACEFUL: If a field is null, the rule is skipped — no crashes.
 *
 * SCORING RULES (6 rules, max 100 points):
 * ┌─────┬─────────────────────────────────┬────────┐
 * │  #  │ Rule                            │ Points │
 * ├─────┼─────────────────────────────────┼────────┤
 * │  1  │ Mergeability not "clean"        │  +20   │
 * │  2  │ Large diff (>500 lines)         │  +20   │
 * │  3  │ Many files changed (>10)        │  +15   │
 * │  4  │ No reviews (count == 0)         │  +15   │
 * │  5  │ Sensitive patterns in title     │  +15   │
 * │  6  │ Very large diff (>1000 lines)   │  +15   │
 * └─────┴─────────────────────────────────┴────────┘
 * Total possible: 100 (capped at 100)
 *
 * WHY @Component:
 * Marks this as a Spring-managed bean so AnalysisService can inject it.
 * We separate it from AnalysisService so:
 *   - Scoring logic can be tested independently.
 *   - If we later add multiple scoring strategies, we can swap them easily.
 */
@Component
public class RiskScorer {

    private static final Logger log = LoggerFactory.getLogger(RiskScorer.class);

    /** Sensitive keywords that suggest risky file areas */
    private static final String[] SENSITIVE_KEYWORDS = {
        "auth", "security", "password", "secret", "token",
        "migration", "database", "schema", "permission", "credential"
    };

    /**
     * Result of the scoring process.
     * Contains the final score and the list of reasons that contributed to it.
     *
     * WHY AN INNER CLASS:
     * The scorer needs to return TWO things (score + reasons).
     * Instead of using a Map or two separate return values,
     * an inner class groups them cleanly and is type-safe.
     */
    public static class ScoringResult {
        private final int score;
        private final List<String> reasons;

        public ScoringResult(int score, List<String> reasons) {
            this.score = score;
            this.reasons = reasons;
        }

        public int getScore() {
            return score;
        }

        public List<String> getReasons() {
            return reasons;
        }
    }

    /**
     * Evaluates a PR and returns a risk score with explanations.
     *
     * @param request The PR metadata to evaluate
     * @return ScoringResult containing the score (0–100) and reason list
     */
    public ScoringResult score(AnalysisRequest request) {
        int totalScore = 0;
        List<String> reasons = new ArrayList<>();

        // Rule 1: Mergeability not clean → +20
        totalScore += scoreMergeability(request.getMergeabilityState(), reasons);

        // Rule 2: Large diff (additions + deletions > 500) → +20
        totalScore += scoreDiffSize(request.getAdditions(), request.getDeletions(), reasons);

        // Rule 3: Many files changed (> 10) → +15
        totalScore += scoreFileCount(request.getChangedFiles(), reasons);

        // Rule 4: No reviews → +15
        totalScore += scoreReviewCount(request.getReviewCount(), reasons);

        // Rule 5: Sensitive patterns in title → +15
        totalScore += scoreSensitiveTitle(request.getTitle(), reasons);

        // Rule 6: Very large diff (> 1000 lines) → +15 (additional penalty)
        totalScore += scoreVeryLargeDiff(request.getAdditions(), request.getDeletions(), reasons);

        // Cap at 100
        totalScore = Math.min(totalScore, 100);

        if (reasons.isEmpty()) {
            reasons.add("No risk factors detected");
        }

        log.debug("Scoring complete: score={}, reasons={}", totalScore, reasons);

        return new ScoringResult(totalScore, reasons);
    }

    /**
     * Converts a numeric score (0–100) into a risk level label.
     *
     * @param score The risk score
     * @return "LOW", "MEDIUM", or "HIGH"
     */
    public String toRiskLevel(int score) {
        if (score <= 30) {
            return "LOW";
        } else if (score <= 60) {
            return "MEDIUM";
        } else {
            return "HIGH";
        }
    }

    // ========== Individual Scoring Rules ==========
    // Each rule follows the same pattern:
    //   1. Check if the data is available (null-safe)
    //   2. Evaluate the condition
    //   3. If triggered: add points + reason
    //   4. If not triggered: return 0

    /**
     * Rule 1: Mergeability not "clean"
     * GitHub's mergeable_state reflects merge conflicts, failing checks, etc.
     * "clean" means everything is fine. Anything else is a risk signal.
     */
    private int scoreMergeability(String mergeabilityState, List<String> reasons) {
        if (mergeabilityState == null || mergeabilityState.isBlank()) {
            return 0; // Data not available — skip rule
        }

        if (!"clean".equalsIgnoreCase(mergeabilityState)) {
            reasons.add("Mergeability state is not clean: " + mergeabilityState + " (+20)");
            return 20;
        }
        return 0;
    }

    /**
     * Rule 2: Large diff (additions + deletions > 500 lines)
     * Bigger changes are harder to review and more likely to introduce bugs.
     */
    private int scoreDiffSize(Integer additions, Integer deletions, List<String> reasons) {
        if (additions == null || deletions == null) {
            return 0; // Data not available — skip rule
        }

        int totalLines = additions + deletions;
        if (totalLines > 500) {
            reasons.add("Large diff: " + totalLines + " lines changed (+20)");
            return 20;
        }
        return 0;
    }

    /**
     * Rule 3: Many files changed (> 10 files)
     * Touching many files increases "blast radius" — more places things can break.
     */
    private int scoreFileCount(Integer changedFiles, List<String> reasons) {
        if (changedFiles == null) {
            return 0; // Data not available — skip rule
        }

        if (changedFiles > 10) {
            reasons.add("Many files changed: " + changedFiles + " files (+15)");
            return 15;
        }
        return 0;
    }

    /**
     * Rule 4: No reviews (reviewCount == 0)
     * Code without any review is a risk — no second pair of eyes.
     */
    private int scoreReviewCount(Integer reviewCount, List<String> reasons) {
        // Treat null as 0 reviews
        int count = (reviewCount != null) ? reviewCount : 0;

        if (count == 0) {
            reasons.add("No reviews yet (+15)");
            return 15;
        }
        return 0;
    }

    /**
     * Rule 5: Sensitive patterns in PR title
     * Titles containing words like "auth", "security", "migration", "database"
     * suggest the PR touches sensitive areas that deserve extra attention.
     */
    private int scoreSensitiveTitle(String title, List<String> reasons) {
        if (title == null || title.isBlank()) {
            return 0;
        }

        String lowerTitle = title.toLowerCase();
        for (String keyword : SENSITIVE_KEYWORDS) {
            if (lowerTitle.contains(keyword)) {
                reasons.add("Title suggests sensitive changes: \"" + keyword + "\" (+15)");
                return 15; // Only add once even if multiple keywords match
            }
        }
        return 0;
    }

    /**
     * Rule 6: Very large diff (additions + deletions > 1000 lines)
     * An additional penalty for extremely large PRs.
     * This stacks ON TOP of Rule 2 (large diff > 500).
     */
    private int scoreVeryLargeDiff(Integer additions, Integer deletions, List<String> reasons) {
        if (additions == null || deletions == null) {
            return 0;
        }

        int totalLines = additions + deletions;
        if (totalLines > 1000) {
            reasons.add("Very large diff: " + totalLines + " lines changed (+15)");
            return 15;
        }
        return 0;
    }
}
