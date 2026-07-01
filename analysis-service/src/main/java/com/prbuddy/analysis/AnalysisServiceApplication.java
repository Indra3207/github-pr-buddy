package com.prbuddy.analysis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Analysis Service — Entry Point
 *
 * This service is responsible for analyzing pull request data.
 * It will:
 *   1. Receive PR metadata from pr-service (via a REST endpoint).
 *   2. Apply rule-based scoring logic (no AI in v1).
 *   3. Return a risk score and a one-line summary.
 *
 * This service is STATELESS — it does not access a database.
 * Think of it as a "calculator" that takes input and produces output.
 *
 * Runs on port 8083 (configured in application.yml).
 */
@SpringBootApplication
public class AnalysisServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnalysisServiceApplication.class, args);
    }
}
