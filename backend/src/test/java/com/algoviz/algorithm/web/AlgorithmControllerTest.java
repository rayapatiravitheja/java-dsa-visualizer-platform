package com.algoviz.algorithm.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AlgorithmController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AlgorithmControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlgorithmModuleService algorithmService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void generateTraceReturnsOrderedStepsForValidInput() throws Exception {
        when(jwtService.parseAccessToken("jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));
        AlgorithmModuleService.TraceResponse resp = new AlgorithmModuleService.TraceResponse(
                "bubble-sort",
                "code",
                1,
                List.of(new AlgorithmModuleService.TraceStep(
                        0,
                        AlgorithmModuleService.TraceOperationType.DONE,
                        1,
                        Map.of("array", List.of(1, 2)),
                        Map.of(),
                        "Done",
                        new AlgorithmModuleService.TraceMetrics(1, 0, 1))));
        when(algorithmService.generateTrace(eq("bubble-sort"), any())).thenReturn(resp);

        mockMvc.perform(post("/api/v1/algorithms/bubble-sort/trace")
                        .header("Authorization", "Bearer jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "arrayInput": [2, 1] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithmSlug").value("bubble-sort"))
                .andExpect(jsonPath("$.totalSteps").value(1));
    }

    @Test
    void generateTraceRejectsEmptyArrayWith400() throws Exception {
        when(jwtService.parseAccessToken("jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));

        mockMvc.perform(post("/api/v1/algorithms/bubble-sort/trace")
                        .header("Authorization", "Bearer jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "arrayInput": [] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
