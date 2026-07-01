package com.prbuddy.analysis.service;

import com.prbuddy.analysis.dto.AnalysisRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RiskScorerTest — Unit Tests for the Risk Scoring Engine
 *
 * WHY UNIT TESTS:
 * RiskScorer is pure business logic with ZERO dependencies.
 * No mocking needed — we create a real instance and test its behavior.
 * This is the simplest and highest-value kind of test.
 *
 * KEY JUNIT 5 ANNOTATIONS:
 * - @Test: Marks a method as a test case.
 * - @BeforeEach: Runs before EACH test method (fresh setup every time).
 * - @DisplayName: Gives the test a readable name in the test report.
 * - @Nested: Groups related tests together (like folders for tests).
 *
 * ASSERTIONS:
 * - assertEquals(expected, actual): Checks two values are equal.
 * - assertTrue(condition): Checks the condition is true.
 * - assertFalse(condition): Checks the condition is false.
 */
class RiskScorerTest {

    private RiskScorer riskScorer;

    /**
     * @BeforeEach runs before EVERY test method.
     * This ensures each test starts with a fresh RiskScorer instance.
     * Tests should NEVER share state — isolation prevents flaky tests.
     */
    @BeforeEach
    void setUp() {
        riskScorer = new RiskScorer();
    }

    // ==================== Rule 1: Mergeability ====================

    @Nested
    @DisplayName("Rule 1: Mergeability")
    class MergeabilityTests {

        @Test
        @DisplayName("Should add 20 points when mergeability is 'dirty'")
        void dirtyMergeability_adds20Points() {
            AnalysisRequest request = buildRequest();
            request.setMergeabilityState("dirty");

            RiskScorer.ScoringResult result = riskScorer.score(request);

            // 20 (dirty) + 15 (no reviews) = 35
            assertTrue(result.getScore() >= 20, "Score should include 20 points for dirty mergeability");
            assertTrue(result.getReasons().stream()
                    .anyMatch(r -> r.contains("Mergeability")));
        }

        @Test
        @DisplayName("Should add 0 points when mergeability is 'clean'")
        void cleanMergeability_addsZeroPoints() {
            AnalysisRequest request = buildRequest();
            request.setMergeabilityState("clean");
            request.setReviewCount(1); // avoid the no-review penalty

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertEquals(0, result.getScore());
        }

        @Test
        @DisplayName("Should skip when mergeability is null")
        void nullMergeability_skipsRule() {
            AnalysisRequest request = buildRequest();
            request.setMergeabilityState(null);
            request.setReviewCount(1);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertEquals(0, result.getScore());
        }
    }

    // ==================== Rule 2: Large Diff ====================

    @Nested
    @DisplayName("Rule 2: Large Diff (>500 lines)")
    class LargeDiffTests {

        @Test
        @DisplayName("Should add 20 points when diff exceeds 500 lines")
        void largeDiff_adds20Points() {
            AnalysisRequest request = buildRequest();
            request.setAdditions(300);
            request.setDeletions(250);
            request.setReviewCount(1);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertTrue(result.getScore() >= 20);
            assertTrue(result.getReasons().stream().anyMatch(r -> r.contains("Large diff")));
        }

        @Test
        @DisplayName("Should add 0 points when diff is under 500 lines")
        void smallDiff_addsZeroPoints() {
            AnalysisRequest request = buildRequest();
            request.setAdditions(100);
            request.setDeletions(50);
            request.setReviewCount(1);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertEquals(0, result.getScore());
        }
    }

    // ==================== Rule 3: File Count ====================

    @Nested
    @DisplayName("Rule 3: Many Files (>10)")
    class FileCountTests {

        @Test
        @DisplayName("Should add 15 points when more than 10 files changed")
        void manyFiles_adds15Points() {
            AnalysisRequest request = buildRequest();
            request.setChangedFiles(15);
            request.setReviewCount(1);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertTrue(result.getScore() >= 15);
            assertTrue(result.getReasons().stream().anyMatch(r -> r.contains("Many files")));
        }
    }

    // ==================== Rule 4: No Reviews ====================

    @Nested
    @DisplayName("Rule 4: No Reviews")
    class ReviewTests {

        @Test
        @DisplayName("Should add 15 points when no reviews exist")
        void noReviews_adds15Points() {
            AnalysisRequest request = buildRequest();
            request.setReviewCount(0);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertTrue(result.getScore() >= 15);
            assertTrue(result.getReasons().stream().anyMatch(r -> r.contains("No reviews")));
        }

        @Test
        @DisplayName("Should treat null review count as zero reviews")
        void nullReviews_treatedAsZero() {
            AnalysisRequest request = buildRequest();
            request.setReviewCount(null);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertTrue(result.getScore() >= 15);
        }
    }

    // ==================== Rule 5: Sensitive Title ====================

    @Nested
    @DisplayName("Rule 5: Sensitive Title")
    class SensitiveTitleTests {

        @Test
        @DisplayName("Should add 15 points for 'auth' keyword in title")
        void authInTitle_adds15Points() {
            AnalysisRequest request = buildRequest();
            request.setTitle("Fix auth token validation");
            request.setReviewCount(1);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertTrue(result.getScore() >= 15);
            assertTrue(result.getReasons().stream().anyMatch(r -> r.contains("sensitive")));
        }

        @Test
        @DisplayName("Should add 0 points for non-sensitive title")
        void normalTitle_addsZeroPoints() {
            AnalysisRequest request = buildRequest();
            request.setTitle("Fix typo in README");
            request.setReviewCount(1);

            RiskScorer.ScoringResult result = riskScorer.score(request);

            assertEquals(0, result.getScore());
        }
    }

    // ==================== Risk Level Conversion ====================

    @Nested
    @DisplayName("Risk Level Conversion")
    class RiskLevelTests {

        @Test
        @DisplayName("Score 0-30 should be LOW")
        void lowScore_returnsLow() {
            assertEquals("LOW", riskScorer.toRiskLevel(0));
            assertEquals("LOW", riskScorer.toRiskLevel(30));
        }

        @Test
        @DisplayName("Score 31-60 should be MEDIUM")
        void mediumScore_returnsMedium() {
            assertEquals("MEDIUM", riskScorer.toRiskLevel(31));
            assertEquals("MEDIUM", riskScorer.toRiskLevel(60));
        }

        @Test
        @DisplayName("Score 61-100 should be HIGH")
        void highScore_returnsHigh() {
            assertEquals("HIGH", riskScorer.toRiskLevel(61));
            assertEquals("HIGH", riskScorer.toRiskLevel(100));
        }
    }

    // ==================== Score Capping ====================

    @Test
    @DisplayName("Score should never exceed 100")
    void score_cappedAt100() {
        AnalysisRequest request = buildRequest();
        request.setMergeabilityState("dirty");       // +20
        request.setAdditions(600);                    // +20 (>500) + 15 (>1000 with deletions)
        request.setDeletions(600);                    // stacks
        request.setChangedFiles(20);                  // +15
        request.setReviewCount(0);                    // +15
        request.setTitle("Fix auth password migration"); // +15

        RiskScorer.ScoringResult result = riskScorer.score(request);

        assertEquals(100, result.getScore(), "Score should be capped at 100");
    }

    // ==================== Helper Method ====================

    /**
     * Creates a minimal, valid AnalysisRequest with safe defaults.
     * Each test customizes only the fields relevant to its rule.
     */
    private AnalysisRequest buildRequest() {
        AnalysisRequest request = new AnalysisRequest();
        request.setPrNumber(1);
        request.setRepoOwner("test-owner");
        request.setRepoName("test-repo");
        request.setTitle("Simple change");
        request.setState("open");
        return request;
    }
}
