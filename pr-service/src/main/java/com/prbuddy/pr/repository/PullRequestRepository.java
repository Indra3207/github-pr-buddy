package com.prbuddy.pr.repository;

import com.prbuddy.pr.entity.PullRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

/**
 * PullRequestRepository — Spring Data JPA Repository
 *
 * WHY THIS CLASS EXISTS:
 * Spring Data JPA auto-generates database operations from an interface.
 * You don't write SQL or implement methods — Spring creates them at runtime.
 *
 * HOW IT WORKS:
 * - JpaRepository<PullRequestEntity, Long> tells Spring:
 *     "This repository works with PullRequestEntity, and the primary key type is Long."
 * - Spring automatically provides: save(), findById(), findAll(), delete(), count(), etc.
 *
 * CUSTOM QUERY METHOD:
 * - findByRepoOwnerAndRepoNameAndPrNumber():
 *   Spring Data JPA reads the method name and generates the SQL query automatically:
 *   SELECT * FROM pull_requests
 *   WHERE repo_owner = ? AND repo_name = ? AND pr_number = ?
 *
 *   This is called "query derivation" — Spring builds queries from method names.
 *   No SQL needed. No implementation needed. Just the method signature.
 *
 * WHY Optional<>:
 *   The PR might not exist in our database yet (first time analyzing it).
 *   Optional makes this explicit: the caller MUST handle the "not found" case.
 *   This prevents NullPointerExceptions.
 *
 * WHY @Repository:
 *   Marks this as a Spring-managed component in the repository layer.
 *   Spring Data JPA would work without it, but it's a good convention
 *   and enables exception translation (converts low-level SQL errors
 *   into Spring's DataAccessException hierarchy).
 */
@Repository
public interface PullRequestRepository extends JpaRepository<PullRequestEntity, Long> {

    /**
     * Find an existing PR record by its natural key (owner + repo + PR number).
     * Used to implement "update on re-analyze" behavior (one row per PR).
     *
     * @param repoOwner  Repository owner (e.g., "spring-projects")
     * @param repoName   Repository name (e.g., "spring-boot")
     * @param prNumber   Pull request number (e.g., 42)
     * @return The existing entity if found, or empty if this PR hasn't been analyzed before
     */
    Optional<PullRequestEntity> findByRepoOwnerAndRepoNameAndPrNumber(
            String repoOwner, String repoName, Integer prNumber);
}
