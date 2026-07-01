package com.prbuddy.auth.repository;

import com.prbuddy.auth.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

/**
 * UserRepository — Data Access Layer for Users
 *
 * WHY findByGithubId:
 * When a user logs in via GitHub OAuth, we get their GitHub numeric ID.
 * We use this to check if they already exist in our database:
 *   - If yes → update their profile (username/email might have changed)
 *   - If no  → create a new record
 *
 * Spring Data auto-generates the SQL from the method name:
 *   SELECT * FROM users WHERE github_id = ?
 */
@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByGithubId(Long githubId);
}
