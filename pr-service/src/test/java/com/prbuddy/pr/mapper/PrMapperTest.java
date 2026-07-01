package com.prbuddy.pr.mapper;

import com.prbuddy.pr.dto.AnalysisServiceRequest;
import com.prbuddy.pr.dto.GitHubPrResponse;
import com.prbuddy.pr.dto.PrAnalysisResponse;
import com.prbuddy.pr.entity.PullRequestEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PrMapperTest — Unit Tests for the Data Mapper
 *
 * PrMapper converts data between three layers:
 *   GitHub API → Entity (database)
 *   Entity → Response DTO (API output)
 *   GitHub API → Analysis Request (for analysis-service)
 *
 * These are pure mapping tests — no mocking needed.
 * Every field mapping should be verified to catch silent data loss.
 */
class PrMapperTest {

    private PrMapper prMapper;

    @BeforeEach
    void setUp() {
        prMapper = new PrMapper();
    }

    // ==================== toEntity ====================

    @Nested
    @DisplayName("toEntity — GitHub → Database")
    class ToEntityTests {

        @Test
        @DisplayName("Should map all fields from GitHub response to entity")
        void mapsAllFields() {
            GitHubPrResponse ghPr = buildGitHubResponse();

            PullRequestEntity entity = prMapper.toEntity(ghPr, "spring-projects", "spring-boot", 3);

            assertEquals(12345L, entity.getGithubPrId());
            assertEquals(42, entity.getPrNumber());
            assertEquals("spring-projects", entity.getRepoOwner());
            assertEquals("spring-boot", entity.getRepoName());
            assertEquals("Fix startup", entity.getTitle());
            assertEquals("open", entity.getState());
            assertFalse(entity.getMerged());
            assertEquals(3, entity.getReviewCount());
            assertEquals("clean", entity.getMergeabilityState());
            assertEquals("octocat", entity.getAuthor());
            assertNotNull(entity.getAnalyzedAt());
        }

        @Test
        @DisplayName("Should handle null user gracefully")
        void nullUser_setsUnknownAuthor() {
            GitHubPrResponse ghPr = buildGitHubResponse();
            ghPr.setUser(null);

            PullRequestEntity entity = prMapper.toEntity(ghPr, "owner", "repo", 0);

            assertEquals("unknown", entity.getAuthor());
        }

        @Test
        @DisplayName("Should handle null merged as false")
        void nullMerged_setsFalse() {
            GitHubPrResponse ghPr = buildGitHubResponse();
            ghPr.setMerged(null);

            PullRequestEntity entity = prMapper.toEntity(ghPr, "owner", "repo", 0);

            assertFalse(entity.getMerged());
        }
    }

    // ==================== updateEntity ====================

    @Nested
    @DisplayName("updateEntity — Refresh existing entity")
    class UpdateEntityTests {

        @Test
        @DisplayName("Should update entity fields without creating new instance")
        void updatesInPlace() {
            PullRequestEntity existing = new PullRequestEntity();
            existing.setId(99L); // Existing DB ID
            existing.setTitle("Old Title");

            GitHubPrResponse ghPr = buildGitHubResponse();
            ghPr.setTitle("New Title");

            prMapper.updateEntity(existing, ghPr, 5);

            assertEquals(99L, existing.getId(), "ID should NOT change on update");
            assertEquals("New Title", existing.getTitle());
            assertEquals(5, existing.getReviewCount());
        }
    }

    // ==================== toResponse ====================

    @Nested
    @DisplayName("toResponse — Entity → API Response")
    class ToResponseTests {

        @Test
        @DisplayName("Should map all entity fields to response DTO")
        void mapsAllFields() {
            PullRequestEntity entity = new PullRequestEntity();
            entity.setId(1L);
            entity.setGithubPrId(12345L);
            entity.setPrNumber(42);
            entity.setRepoOwner("spring-projects");
            entity.setRepoName("spring-boot");
            entity.setTitle("Fix startup");
            entity.setState("open");
            entity.setMerged(false);
            entity.setReviewCount(3);
            entity.setRiskScore(45);
            entity.setRiskLevel("MEDIUM");
            entity.setSummary("Medium PR.");
            entity.setAuthor("octocat");

            PrAnalysisResponse response = prMapper.toResponse(entity);

            assertEquals(1L, response.getId());
            assertEquals(42, response.getPrNumber());
            assertEquals("MEDIUM", response.getRiskLevel());
            assertEquals(45, response.getRiskScore());
            assertEquals("Medium PR.", response.getSummary());
            assertEquals("octocat", response.getAuthor());
        }
    }

    // ==================== toAnalysisRequest ====================

    @Nested
    @DisplayName("toAnalysisRequest — GitHub → Analysis Service")
    class ToAnalysisRequestTests {

        @Test
        @DisplayName("Should map GitHub data into analysis request DTO")
        void mapsCorrectly() {
            GitHubPrResponse ghPr = buildGitHubResponse();

            AnalysisServiceRequest result = prMapper.toAnalysisRequest(ghPr, "owner", "repo", 2);

            assertEquals(42, result.getPrNumber());
            assertEquals("owner", result.getRepoOwner());
            assertEquals("repo", result.getRepoName());
            assertEquals("Fix startup", result.getTitle());
            assertEquals("open", result.getState());
            assertEquals(2, result.getReviewCount());
            assertEquals(10, result.getChangedFiles());
            assertEquals(200, result.getAdditions());
            assertEquals(50, result.getDeletions());
            assertEquals("octocat", result.getAuthor());
        }
    }

    // ==================== Helper ====================

    private GitHubPrResponse buildGitHubResponse() {
        GitHubPrResponse ghPr = new GitHubPrResponse();
        ghPr.setId(12345L);
        ghPr.setNumber(42);
        ghPr.setTitle("Fix startup");
        ghPr.setState("open");
        ghPr.setMerged(false);
        ghPr.setMergeableState("clean");
        ghPr.setChangedFiles(10);
        ghPr.setAdditions(200);
        ghPr.setDeletions(50);
        ghPr.setCreatedAt(Instant.now());
        ghPr.setUpdatedAt(Instant.now());

        GitHubPrResponse.User user = new GitHubPrResponse.User();
        user.setLogin("octocat");
        ghPr.setUser(user);

        return ghPr;
    }
}
