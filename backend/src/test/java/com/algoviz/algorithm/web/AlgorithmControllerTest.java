package com.algoviz.algorithm.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.exception.ApiException;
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

    @Test
    void getAlgorithmReturnsExpandedCategoryMetadataAndTraceSupportedFlag() throws Exception {
        when(jwtService.parseAccessToken("jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));

        AlgorithmModuleService.AlgorithmDetailResponse detail = new AlgorithmModuleService.AlgorithmDetailResponse(
                "bubble-sort",
                "Bubble Sort",
                AlgorithmCategory.SORTING,
                null,
                PriorityTier.P0,
                "Repeatedly compares adjacent pairs.",
                "O(n^2)",
                "O(1)",
                "public static void bubbleSort(int[] arr) {}",
                Map.of("arrayInput", List.of(5, 1, 4, 2, 8)),
                30,
                false,
                true,
                true,
                null,
                1);
        when(algorithmService.getAlgorithm("bubble-sort")).thenReturn(detail);

        AlgorithmModuleService.AlgorithmSummary summary = new AlgorithmModuleService.AlgorithmSummary(
                "linear-search",
                "Linear Search",
                AlgorithmCategory.ARRAYS_TECHNIQUES,
                null,
                PriorityTier.P0,
                "O(n)",
                "O(1)",
                false,
                true,
                null,
                1);
        when(algorithmService.listAlgorithms(AlgorithmCategory.SEARCHING, null, null))
                .thenReturn(List.of(summary));

        mockMvc.perform(get("/api/v1/algorithms/bubble-sort").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("SORTING"))
                .andExpect(jsonPath("$.traceSupported").value(true))
                .andExpect(jsonPath("$.stable").value(true))
                .andExpect(jsonPath("$.displayOrder").value(1));

        mockMvc.perform(get("/api/v1/algorithms")
                        .param("category", "SEARCHING")
                        .header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("linear-search"))
                .andExpect(jsonPath("$[0].category").value("ARRAYS_TECHNIQUES"))
                .andExpect(jsonPath("$[0].traceSupported").value(true));
    }

    @Test
    void generateTraceReturns422ForReferenceOnlyAlgorithm() throws Exception {
        when(jwtService.parseAccessToken("jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));
        when(algorithmService.generateTrace(eq("kmp-pattern-matching"), any()))
                .thenThrow(ApiException.unprocessable(
                        "TRACE_NOT_SUPPORTED",
                        "Interactive step trace is not yet available for kmp-pattern-matching; use Java Sandbox or Reference view."));

        mockMvc.perform(post("/api/v1/algorithms/kmp-pattern-matching/trace")
                        .header("Authorization", "Bearer jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TRACE_NOT_SUPPORTED"));
    }
}
