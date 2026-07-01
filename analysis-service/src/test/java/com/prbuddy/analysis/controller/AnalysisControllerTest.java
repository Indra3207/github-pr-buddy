package com.prbuddy.analysis.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prbuddy.analysis.dto.AnalysisRequest;
import com.prbuddy.analysis.dto.AnalysisResponse;
import com.prbuddy.analysis.service.AnalysisService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AnalysisControllerTest — MockMvc Controller Tests
 *
 * WHY MockMvc:
 * MockMvc simulates HTTP requests WITHOUT starting a real server.
 * It tests the full Spring MVC layer:
 *   - JSON deserialization
 *   - @Valid validation
 *   - Controller method execution
 *   - Exception handler formatting
 *   - JSON serialization of the response
 *
 * KEY ANNOTATION:
 * @WebMvcTest(AnalysisController.class):
 *   - Loads ONLY the web layer (controller + exception handler).
 *   - Does NOT load services, repositories, or database.
 *   - Much faster than @SpringBootTest.
 *   - We must @MockBean any dependency the controller needs.
 *
 * @MockBean vs @Mock:
 *   - @Mock (Mockito): Creates a mock in pure Java (no Spring).
 *   - @MockBean (Spring): Creates a mock AND registers it in Spring's context,
 *     replacing the real bean. Required when using @WebMvcTest.
 */
@WebMvcTest(AnalysisController.class)
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AnalysisService analysisService;

    @Test
    @DisplayName("POST /api/analysis/evaluate — should return 200 with valid request")
    void evaluate_validRequest_returns200() throws Exception {
        // ARRANGE: Build a valid request and stub the service
        AnalysisRequest request = buildValidRequest();
        AnalysisResponse mockResponse = new AnalysisResponse(
                45, "MEDIUM", "Medium PR.", List.of("No reviews"), Instant.now()
        );
        when(analysisService.evaluate(any())).thenReturn(mockResponse);

        // ACT & ASSERT
        mockMvc.perform(post("/api/analysis/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskScore").value(45))
                .andExpect(jsonPath("$.riskLevel").value("MEDIUM"))
                .andExpect(jsonPath("$.summary").value("Medium PR."));
    }

    @Test
    @DisplayName("POST /api/analysis/evaluate — should return 400 when title is blank")
    void evaluate_blankTitle_returns400() throws Exception {
        AnalysisRequest request = buildValidRequest();
        request.setTitle(""); // Invalid!

        mockMvc.perform(post("/api/analysis/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("POST /api/analysis/evaluate — should return 400 when prNumber is null")
    void evaluate_nullPrNumber_returns400() throws Exception {
        AnalysisRequest request = buildValidRequest();
        request.setPrNumber(null); // Invalid!

        mockMvc.perform(post("/api/analysis/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/analysis/evaluate — should return 400 when repoOwner is missing")
    void evaluate_missingRepoOwner_returns400() throws Exception {
        AnalysisRequest request = buildValidRequest();
        request.setRepoOwner(""); // Invalid!

        mockMvc.perform(post("/api/analysis/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    private AnalysisRequest buildValidRequest() {
        AnalysisRequest request = new AnalysisRequest();
        request.setPrNumber(42);
        request.setRepoOwner("spring-projects");
        request.setRepoName("spring-boot");
        request.setTitle("Fix startup");
        request.setState("open");
        request.setReviewCount(2);
        request.setAdditions(50);
        request.setDeletions(20);
        request.setChangedFiles(3);
        return request;
    }
}
