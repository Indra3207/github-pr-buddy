package com.prbuddy.analysis.service;

import com.prbuddy.analysis.dto.AnalysisRequest;
import com.prbuddy.analysis.dto.AnalysisResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AnalysisServiceTest — Unit Test with Mocking
 *
 * WHY MOCKING:
 * AnalysisService depends on RiskScorer and SummaryBuilder.
 * In a UNIT test, we isolate AnalysisService by replacing its dependencies
 * with "mock" objects — fake versions that return whatever we tell them to.
 *
 * KEY MOCKITO ANNOTATIONS:
 * - @Mock: Creates a fake (mock) version of a class.
 * - @InjectMocks: Creates a REAL instance of the class under test,
 *   and automatically injects the @Mock objects into its constructor.
 * - @ExtendWith(MockitoExtension.class): Tells JUnit 5 to activate Mockito.
 *
 * KEY MOCKITO METHODS:
 * - when(mock.method()).thenReturn(value): STUBBING — tells the mock what to return.
 * - verify(mock).method(): VERIFICATION — checks that a method was actually called.
 */
@ExtendWith(MockitoExtension.class)
class AnalysisServiceTest {

    @Mock
    private RiskScorer riskScorer;

    @Mock
    private SummaryBuilder summaryBuilder;

    @InjectMocks
    private AnalysisService analysisService;

    private AnalysisRequest request;

    @BeforeEach
    void setUp() {
        request = new AnalysisRequest();
        request.setPrNumber(42);
        request.setRepoOwner("spring-projects");
        request.setRepoName("spring-boot");
        request.setTitle("Fix startup");
        request.setState("open");
    }

    @Test
    @DisplayName("Should orchestrate scoring and summary generation")
    void evaluate_orchestratesCorrectly() {
        // ARRANGE: Tell the mocks what to return
        RiskScorer.ScoringResult mockResult = new RiskScorer.ScoringResult(45, List.of("No reviews yet (+15)"));
        when(riskScorer.score(any(AnalysisRequest.class))).thenReturn(mockResult);
        when(riskScorer.toRiskLevel(45)).thenReturn("MEDIUM");
        when(summaryBuilder.buildSummary(any(), eq("MEDIUM"))).thenReturn("Medium PR with medium risk.");

        // ACT: Call the real method
        AnalysisResponse response = analysisService.evaluate(request);

        // ASSERT: Verify the response is assembled correctly
        assertEquals(45, response.getRiskScore());
        assertEquals("MEDIUM", response.getRiskLevel());
        assertEquals("Medium PR with medium risk.", response.getSummary());
        assertEquals(1, response.getReasons().size());
        assertNotNull(response.getAnalyzedAt());

        // VERIFY: Ensure the mocks were actually called
        verify(riskScorer).score(request);
        verify(riskScorer).toRiskLevel(45);
        verify(summaryBuilder).buildSummary(request, "MEDIUM");
    }

    @Test
    @DisplayName("Should pass the correct risk level to SummaryBuilder")
    void evaluate_passesCorrectRiskLevel() {
        RiskScorer.ScoringResult highResult = new RiskScorer.ScoringResult(85, List.of("Many issues"));
        when(riskScorer.score(any())).thenReturn(highResult);
        when(riskScorer.toRiskLevel(85)).thenReturn("HIGH");
        when(summaryBuilder.buildSummary(any(), eq("HIGH"))).thenReturn("High risk PR.");

        AnalysisResponse response = analysisService.evaluate(request);

        assertEquals("HIGH", response.getRiskLevel());
        verify(summaryBuilder).buildSummary(any(), eq("HIGH"));
    }
}
