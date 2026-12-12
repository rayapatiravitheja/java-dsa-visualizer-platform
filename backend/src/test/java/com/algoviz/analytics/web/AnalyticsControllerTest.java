package com.algoviz.analytics.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AnalyticsController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalyticsModuleService analyticsService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void analyticsEndpointsRequireAuthenticationAndReturnStudentMetrics() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/me/summary")).andExpect(status().isUnauthorized());

        UUID userId = UUID.randomUUID();
        when(jwtService.parseAccessToken("jwt")).thenReturn(Optional.of(new AuthPrincipal(userId, "ada", "STUDENT")));
        when(analyticsService.getMyProgressSummary(userId))
                .thenReturn(new AnalyticsModuleService.StudentProgressSummaryResponse(2, 5, 1, 3, List.of()));
        when(analyticsService.getMyTopicMastery(userId))
                .thenReturn(List.of(new AnalyticsModuleService.TopicMasteryItem(
                        "sorting", "Sorting", 75.0, 100.0, 50.0, 80.0)));
        when(analyticsService.getMyRecommendations(userId))
                .thenReturn(List.of(new AnalyticsModuleService.TopicRecommendation(
                        "sorting", "Sorting", "Practice challenges", 75.0)));

        mockMvc.perform(get("/api/v1/analytics/me/summary").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedLessons").value(2));

        mockMvc.perform(get("/api/v1/analytics/me/topics").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].topicSlug").value("sorting"));

        mockMvc.perform(get("/api/v1/analytics/me/recommendations").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currentMasteryPct").value(75.0));
    }
}
