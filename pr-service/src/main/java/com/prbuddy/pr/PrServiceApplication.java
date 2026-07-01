package com.prbuddy.pr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * PR Service — Entry Point
 *
 * This is the core service of GitHub PR Buddy. It will:
 *   1. Receive requests to analyze a pull request.
 *   2. Fetch PR details from GitHub's API.
 *   3. Send PR data to analysis-service for scoring.
 *   4. Store the results in PostgreSQL.
 *   5. Return the summary to the caller.
 *
 * @EnableFeignClients — tells Spring to scan for @FeignClient interfaces
 * and create HTTP client implementations for them automatically.
 * Even though we haven't created any Feign clients yet, enabling it now
 * means the infrastructure is ready when we add them in the next phase.
 *
 * Runs on port 8082 (configured in application.yml).
 */
@SpringBootApplication
@EnableFeignClients
public class PrServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrServiceApplication.class, args);
    }
}
