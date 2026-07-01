package com.prbuddy.pr.repository;

import com.prbuddy.pr.entity.PullRequestEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PullRequestRepositoryTest — Repository Tests with H2
 *
 * WHY @DataJpaTest:
 * - Loads ONLY the JPA layer (entities, repositories, Hibernate).
 * - Uses an in-memory H2 database (not PostgreSQL).
 * - Auto-configures the database from entity annotations.
 * - Rolls back each test automatically (clean slate every time).
 * - Much faster than @SpringBootTest.
 *
 * WHY H2 INSTEAD OF POSTGRESQL:
 * Tests should be fast, isolated, and repeatable.
 * H2 starts in milliseconds, needs no installation, and supports
 * the same SQL that PostgreSQL does for our simple queries.
 *
 * WHAT WE TEST:
 * We test our CUSTOM query method: findByRepoOwnerAndRepoNameAndPrNumber.
 * Spring Data JPA generates the SQL from the method name — we need to
 * verify it generates the correct query.
 *
 * @ActiveProfiles("test") tells Spring to load application-test.yml
 * which points to H2 instead of PostgreSQL.
 */
@DataJpaTest
@ActiveProfiles("test")
class PullRequestRepositoryTest {

    @Autowired
    private PullRequestRepository pullRequestRepository;

    private PullRequestEntity savedEntity;

    @BeforeEach
    void setUp() {
        pullRequestRepository.deleteAll();

        PullRequestEntity entity = new PullRequestEntity();
        entity.setGithubPrId(12345L);
        entity.setPrNumber(42);
        entity.setRepoOwner("spring-projects");
        entity.setRepoName("spring-boot");
        entity.setTitle("Fix startup performance");
        entity.setState("open");
        entity.setMerged(false);
        entity.setReviewCount(3);
        entity.setRiskScore(30);
        entity.setRiskLevel("LOW");
        entity.setSummary("Small PR with low risk.");
        entity.setAuthor("octocat");
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        entity.setAnalyzedAt(Instant.now());

        savedEntity = pullRequestRepository.save(entity);
    }

    @Test
    @DisplayName("Should find PR by owner, repo, and number")
    void findByNaturalKey_found() {
        Optional<PullRequestEntity> result = pullRequestRepository
                .findByRepoOwnerAndRepoNameAndPrNumber("spring-projects", "spring-boot", 42);

        assertTrue(result.isPresent());
        assertEquals("Fix startup performance", result.get().getTitle());
        assertEquals("octocat", result.get().getAuthor());
    }

    @Test
    @DisplayName("Should return empty when PR does not exist")
    void findByNaturalKey_notFound() {
        Optional<PullRequestEntity> result = pullRequestRepository
                .findByRepoOwnerAndRepoNameAndPrNumber("nonexistent", "repo", 999);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should save and retrieve entity with all fields")
    void save_persistsAllFields() {
        PullRequestEntity found = pullRequestRepository.findById(savedEntity.getId()).orElseThrow();

        assertEquals(12345L, found.getGithubPrId());
        assertEquals(42, found.getPrNumber());
        assertEquals("spring-projects", found.getRepoOwner());
        assertEquals("spring-boot", found.getRepoName());
        assertEquals("open", found.getState());
        assertEquals(30, found.getRiskScore());
        assertEquals("LOW", found.getRiskLevel());
    }

    @Test
    @DisplayName("Should update existing entity")
    void update_modifiesEntity() {
        savedEntity.setRiskScore(75);
        savedEntity.setRiskLevel("HIGH");
        pullRequestRepository.save(savedEntity);

        PullRequestEntity updated = pullRequestRepository.findById(savedEntity.getId()).orElseThrow();

        assertEquals(75, updated.getRiskScore());
        assertEquals("HIGH", updated.getRiskLevel());
    }

    @Test
    @DisplayName("Should delete entity")
    void delete_removesEntity() {
        pullRequestRepository.delete(savedEntity);

        Optional<PullRequestEntity> result = pullRequestRepository.findById(savedEntity.getId());

        assertTrue(result.isEmpty());
    }
}
