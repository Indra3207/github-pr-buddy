package com.prbuddy.pr.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prbuddy.pr.dto.PrAnalysisResponse;
import com.prbuddy.pr.dto.PrAnalyzeRequest;
import com.prbuddy.pr.service.PrService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * PrControllerTest — MockMvc Tests for PR Service API
 *
 * Tests the HTTP layer: request parsing, validation, and response formatting.
 * The service layer is entirely mocked.
 */
@WebMvcTest(PrController.class)
class PrControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PrService prService;

    @Test
    @DisplayName("POST /api/pr/analyze — should return 200 for valid request")
    void analyze_validRequest_returns200() throws Exception {
        PrAnalyzeRequest request = new PrAnalyzeRequest("spring-projects", "spring-boot", 42);

        PrAnalysisResponse mockResponse = new PrAnalysisResponse();
        mockResponse.setId(1L);
        mockResponse.setRiskScore(30);
        mockResponse.setRiskLevel("LOW");

        when(prService.analyzePr(any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/pr/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskScore").value(30))
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }

    @Test
    @DisplayName("POST /api/pr/analyze — should return 400 when owner is blank")
    void analyze_blankOwner_returns400() throws Exception {
        PrAnalyzeRequest request = new PrAnalyzeRequest("", "spring-boot", 42);

        mockMvc.perform(post("/api/pr/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/pr/analyze — should return 400 when repo is blank")
    void analyze_blankRepo_returns400() throws Exception {
        PrAnalyzeRequest request = new PrAnalyzeRequest("spring-projects", "", 42);

        mockMvc.perform(post("/api/pr/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/pr/analyze — should return 400 when prNumber is 0")
    void analyze_zeroPrNumber_returns400() throws Exception {
        PrAnalyzeRequest request = new PrAnalyzeRequest("spring-projects", "spring-boot", 0);

        mockMvc.perform(post("/api/pr/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/pr/analyze — should return 400 when body is empty")
    void analyze_emptyBody_returns400() throws Exception {
        mockMvc.perform(post("/api/pr/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
