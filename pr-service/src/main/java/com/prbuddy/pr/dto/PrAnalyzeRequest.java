package com.prbuddy.pr.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for PR Analysis
 *
 * WHY THIS CLASS EXISTS:
 * When someone calls POST /api/pr/analyze, they send a JSON body.
 * This class defines the EXACT shape of that JSON. Spring Boot automatically
 * converts the JSON into this Java object (called "deserialization").
 *
 * WHY USE VALIDATION ANNOTATIONS:
 * - @NotBlank ensures the field is not null AND not empty ("" or "  ").
 * - @NotNull ensures the field is present.
 * - @Min(1) ensures the PR number is at least 1.
 *
 * When the controller uses @Valid on this parameter, Spring automatically
 * checks these rules BEFORE your code runs. If validation fails, Spring
 * returns a 400 Bad Request with details about what went wrong.
 *
 * WHY A SEPARATE DTO INSTEAD OF PASSING RAW STRINGS:
 * - Groups related parameters together.
 * - Validation happens in ONE place (here), not scattered across the service.
 * - If the request shape changes, only this class changes.
 *
 * Example request body:
 * {
 *   "owner": "spring-projects",
 *   "repo": "spring-boot",
 *   "prNumber": 42
 * }
 */
public class PrAnalyzeRequest {

    @NotBlank(message = "owner: must not be blank")
    private String owner;

    @NotBlank(message = "repo: must not be blank")
    private String repo;

    @NotNull(message = "prNumber: must not be null")
    @Min(value = 1, message = "prNumber: must be at least 1")
    private Integer prNumber;

    // Default constructor — required by Jackson for JSON deserialization
    public PrAnalyzeRequest() {
    }

    public PrAnalyzeRequest(String owner, String repo, Integer prNumber) {
        this.owner = owner;
        this.repo = repo;
        this.prNumber = prNumber;
    }

    // Getters and setters — Jackson uses these to read/write fields
    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getRepo() {
        return repo;
    }

    public void setRepo(String repo) {
        this.repo = repo;
    }

    public Integer getPrNumber() {
        return prNumber;
    }

    public void setPrNumber(Integer prNumber) {
        this.prNumber = prNumber;
    }
}
