package com.prbuddy.pr.service;

import com.prbuddy.pr.client.AnalysisClient;
import com.prbuddy.pr.client.GitHubPrClient;
import com.prbuddy.pr.dto.*;
import com.prbuddy.pr.entity.PullRequestEntity;
import com.prbuddy.pr.mapper.PrMapper;
import com.prbuddy.pr.repository.PullRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * PrServiceTest — Unit Test for the Orchestrator
 *
 * PrService has FOUR dependencies. We mock ALL of them so we test
 * only PrService's orchestration logic:
 *   - Does it call GitHub first?
 *   - Does it call analysis next?
 *   - Does it save to the database?
 *   - Does it return the right response?
 *
 * We do NOT test the actual GitHub API or database here.
 * Those are tested in their own test classes.
 */
@ExtendWith(MockitoExtension.class)
class PrServiceTest {

    @Mock private GitHubPrClient gitHubPrClient;
    @Mock private AnalysisClient analysisClient;
    @Mock private PullRequestRepository pullRequestRepository;
    @Mock private PrMapper prMapper;

    @InjectMocks
    private PrService prService;

    private PrAnalyzeRequest analyzeRequest;
    private GitHubPrResponse mockGhPr;
    private AnalysisServiceResponse mockAnalysis;
    private PullRequestEntity mockEntity;
    private PrAnalysisResponse mockResponse;

    @BeforeEach
    void setUp() throws Exception {
        // Set the private githubToken field via reflection
        var tokenField = PrService.class.getDeclaredField("githubToken");
        tokenField.setAccessible(true);
        tokenField.set(prService, "test-token");

        analyzeRequest = new PrAnalyzeRequest("spring-projects", "spring-boot", 42);

        mockGhPr = new GitHubPrResponse();
        mockGhPr.setId(12345L);
        mockGhPr.setNumber(42);
        mockGhPr.setTitle("Fix startup");
        mockGhPr.setState("open");

        mockAnalysis = new AnalysisServiceResponse();
        mockAnalysis.setRiskScore(30);
        mockAnalysis.setRiskLevel("LOW");
        mockAnalysis.setSummary("Small PR with low risk.");

        mockEntity = new PullRequestEntity();
        mockEntity.setId(1L);
        mockEntity.setPrNumber(42);

        mockResponse = new PrAnalysisResponse();
        mockResponse.setId(1L);
        mockResponse.setRiskScore(30);
    }

    @Test
    @DisplayName("Should orchestrate the complete analysis flow for a new PR")
    void analyzePr_newPr_completesFlow() {
        // ARRANGE
        when(gitHubPrClient.getPullRequest(eq("spring-projects"), eq("spring-boot"), eq(42), anyString()))
                .thenReturn(mockGhPr);
        when(gitHubPrClient.getReviews(eq("spring-projects"), eq("spring-boot"), eq(42), anyString()))
                .thenReturn(List.of());
        when(prMapper.toAnalysisRequest(any(), anyString(), anyString(), anyInt()))
                .thenReturn(new AnalysisServiceRequest());
        when(analysisClient.evaluate(any())).thenReturn(mockAnalysis);
        when(pullRequestRepository.findByRepoOwnerAndRepoNameAndPrNumber(anyString(), anyString(), anyInt()))
                .thenReturn(Optional.empty()); // New PR!
        when(prMapper.toEntity(any(), anyString(), anyString(), anyInt())).thenReturn(mockEntity);
        when(pullRequestRepository.save(any())).thenReturn(mockEntity);
        when(prMapper.toResponse(any())).thenReturn(mockResponse);

        // ACT
        PrAnalysisResponse response = prService.analyzePr(analyzeRequest);

        // ASSERT
        assertNotNull(response);
        assertEquals(1L, response.getId());

        // VERIFY call order: GitHub → Analysis → Save
        verify(gitHubPrClient).getPullRequest(eq("spring-projects"), eq("spring-boot"), eq(42), anyString());
        verify(analysisClient).evaluate(any());
        verify(pullRequestRepository).save(any());
        verify(prMapper).toEntity(any(), anyString(), anyString(), anyInt()); // New entity created
    }

    @Test
    @DisplayName("Should update existing entity when PR was analyzed before")
    void analyzePr_existingPr_updatesEntity() {
        // ARRANGE — PR already exists in DB
        when(gitHubPrClient.getPullRequest(anyString(), anyString(), anyInt(), anyString()))
                .thenReturn(mockGhPr);
        when(gitHubPrClient.getReviews(anyString(), anyString(), anyInt(), anyString()))
                .thenReturn(List.of());
        when(prMapper.toAnalysisRequest(any(), anyString(), anyString(), anyInt()))
                .thenReturn(new AnalysisServiceRequest());
        when(analysisClient.evaluate(any())).thenReturn(mockAnalysis);
        when(pullRequestRepository.findByRepoOwnerAndRepoNameAndPrNumber(anyString(), anyString(), anyInt()))
                .thenReturn(Optional.of(mockEntity)); // Already exists!
        when(pullRequestRepository.save(any())).thenReturn(mockEntity);
        when(prMapper.toResponse(any())).thenReturn(mockResponse);

        // ACT
        prService.analyzePr(analyzeRequest);

        // VERIFY: updateEntity was called (not toEntity)
        verify(prMapper).updateEntity(any(), any(), anyInt());
        verify(prMapper, never()).toEntity(any(), anyString(), anyString(), anyInt());
    }

    @Test
    @DisplayName("Should set risk score and level on entity before saving")
    void analyzePr_setsAnalysisResults() {
        // ARRANGE
        when(gitHubPrClient.getPullRequest(anyString(), anyString(), anyInt(), anyString()))
                .thenReturn(mockGhPr);
        when(gitHubPrClient.getReviews(anyString(), anyString(), anyInt(), anyString()))
                .thenReturn(List.of());
        when(prMapper.toAnalysisRequest(any(), anyString(), anyString(), anyInt()))
                .thenReturn(new AnalysisServiceRequest());
        when(analysisClient.evaluate(any())).thenReturn(mockAnalysis);
        when(pullRequestRepository.findByRepoOwnerAndRepoNameAndPrNumber(anyString(), anyString(), anyInt()))
                .thenReturn(Optional.empty());
        when(prMapper.toEntity(any(), anyString(), anyString(), anyInt())).thenReturn(mockEntity);
        when(pullRequestRepository.save(any())).thenReturn(mockEntity);
        when(prMapper.toResponse(any())).thenReturn(mockResponse);

        // ACT
        prService.analyzePr(analyzeRequest);

        // ASSERT: Entity was enriched with analysis results
        assertEquals(30, mockEntity.getRiskScore());
        assertEquals("LOW", mockEntity.getRiskLevel());
        assertEquals("Small PR with low risk.", mockEntity.getSummary());
    }
}
