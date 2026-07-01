package com.prbuddy.analysis.service;

import com.prbuddy.analysis.dto.AnalysisRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SummaryBuilderTest — Unit Tests for Summary Generation
 *
 * SummaryBuilder is pure text logic — no dependencies, no mocking needed.
 * We verify that the generated sentences correctly reflect the PR metadata.
 */
class SummaryBuilderTest {

    private SummaryBuilder summaryBuilder;

    @BeforeEach
    void setUp() {
        summaryBuilder = new SummaryBuilder();
    }

    @Test
    @DisplayName("Should generate 'Small PR' for small diff")
    void smallPr_generatesSmallLabel() {
        AnalysisRequest request = buildRequest(50, 20, 3);

        String summary = summaryBuilder.buildSummary(request, "LOW");

        assertTrue(summary.startsWith("Small PR"), "Should start with 'Small PR' but was: " + summary);
        assertTrue(summary.contains("low risk"));
    }

    @Test
    @DisplayName("Should generate 'Large PR' for large diff")
    void largePr_generatesLargeLabel() {
        AnalysisRequest request = buildRequest(400, 200, 15);

        String summary = summaryBuilder.buildSummary(request, "HIGH");

        assertTrue(summary.startsWith("Large PR"));
        assertTrue(summary.contains("high risk"));
    }

    @Test
    @DisplayName("Should mention 'sensitive areas' for auth-related titles")
    void sensitiveTitle_mentionsSensitiveAreas() {
        AnalysisRequest request = buildRequest(50, 20, 3);
        request.setTitle("Fix authentication bug");

        String summary = summaryBuilder.buildSummary(request, "MEDIUM");

        assertTrue(summary.contains("sensitive areas"));
    }

    @Test
    @DisplayName("Should mention 'no reviews' when review count is 0")
    void noReviews_mentionsNoReviews() {
        AnalysisRequest request = buildRequest(50, 20, 3);
        request.setReviewCount(0);

        String summary = summaryBuilder.buildSummary(request, "LOW");

        assertTrue(summary.contains("no reviews"));
    }

    @Test
    @DisplayName("Should mention review count when reviews exist")
    void withReviews_mentionsCount() {
        AnalysisRequest request = buildRequest(50, 20, 3);
        request.setReviewCount(3);

        String summary = summaryBuilder.buildSummary(request, "LOW");

        assertTrue(summary.contains("3 reviews"));
    }

    @Test
    @DisplayName("Should handle null additions/deletions gracefully")
    void nullSizeData_generatesUnknownSize() {
        AnalysisRequest request = buildRequest(null, null, null);

        String summary = summaryBuilder.buildSummary(request, "LOW");

        assertTrue(summary.contains("Unknown-size"));
    }

    private AnalysisRequest buildRequest(Integer additions, Integer deletions, Integer changedFiles) {
        AnalysisRequest request = new AnalysisRequest();
        request.setPrNumber(1);
        request.setRepoOwner("test-owner");
        request.setRepoName("test-repo");
        request.setTitle("Simple change");
        request.setState("open");
        request.setAdditions(additions);
        request.setDeletions(deletions);
        request.setChangedFiles(changedFiles);
        request.setReviewCount(1);
        return request;
    }
}
