package com.algoviz.qa;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.exception.ApiException;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.execution.service.ExecutionSseService;
import com.algoviz.execution.web.ExecutionController;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.web.LearningController;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.practice.domain.ChallengeDifficulty;
import com.algoviz.practice.web.ChallengeController;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ExecutionController.class, ChallengeController.class, LearningController.class})
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class SecurityRbacAndIdorWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExecutionModuleService executionService;

    @MockitoBean
    private ExecutionSseService sseService;

    @MockitoBean
    private PracticeModuleService practiceService;

    @MockitoBean
    private LearningModuleService learningService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void unauthenticatedRequestsReturnStructured401EnvelopeWithoutStackTrace() throws Exception {
        mockMvc.perform(get("/api/v1/challenges"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());

        mockMvc.perform(get("/api/v1/courses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(post("/api/v1/executions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCode\":\"class Main {}\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void executionEndpointsEnforceJobOwnershipIdor403AndRateLimit429() throws Exception {
        UUID intruderId = UUID.randomUUID();
        UUID foreignJobId = UUID.randomUUID();
        when(jwtService.parseAccessToken("intruder-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(intruderId, "mallory", "STUDENT")));

        when(executionService.getJob(intruderId, "STUDENT", foreignJobId))
                .thenThrow(ApiException.forbidden("EXECUTION_FORBIDDEN", "Not authorized to inspect this job"));
        when(sseService.streamJob(intruderId, "STUDENT", foreignJobId))
                .thenThrow(ApiException.forbidden("EXECUTION_FORBIDDEN", "Not authorized to stream this job"));
        when(executionService.enqueueFreeform(eq(intruderId), any()))
                .thenThrow(ApiException.rateLimited("RATE_LIMITED", "Sandbox submission rate limit exceeded"));

        mockMvc.perform(get("/api/v1/executions/" + foreignJobId).header("Authorization", "Bearer intruder-jwt"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EXECUTION_FORBIDDEN"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Exception"))));

        mockMvc.perform(get("/api/v1/executions/" + foreignJobId + "/events")
                        .header("Authorization", "Bearer intruder-jwt"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EXECUTION_FORBIDDEN"));

        mockMvc.perform(post("/api/v1/executions")
                        .header("Authorization", "Bearer intruder-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCode\":\"public class Main {}\",\"stdinPayload\":\"\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }

    @Test
    void challengeEndpointExcludesHiddenTestFlagsAndValidatesSlugsCleanly() throws Exception {
        UUID studentId = UUID.randomUUID();
        when(jwtService.parseAccessToken("student-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(studentId, "ada", "STUDENT")));

        PracticeModuleService.ChallengeDetailResponse response = new PracticeModuleService.ChallengeDetailResponse(
                UUID.randomUUID(),
                "two-sum-java",
                "Two Sum",
                "Find matching indices.",
                ChallengeDifficulty.EASY,
                "class Solution {}",
                "int[] twoSum(int[] nums, int target)",
                3000,
                256,
                List.of(new PracticeModuleService.PublicTestCase(1, "2,7,11,15|9", "[0,1]", "2 + 7 = 9")));
        when(practiceService.getChallengeBySlug("two-sum-java")).thenReturn(response);

        mockMvc.perform(get("/api/v1/challenges/two-sum-java").header("Authorization", "Bearer student-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicTestCases[0].inputPayload").value("2,7,11,15|9"))
                .andExpect(jsonPath("$.publicTestCases[0].isHidden").doesNotExist())
                .andExpect(jsonPath("$.publicTestCases[0].hidden").doesNotExist());

        mockMvc.perform(get("/api/v1/challenges/INVALID_SLUG!").header("Authorization", "Bearer student-jwt"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
