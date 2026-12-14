package com.algoviz.core.web;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.exception.ApiException;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PublicShowcaseController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class PublicShowcaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlgorithmModuleService algorithmService;

    @MockitoBean
    private LearningModuleService learningService;

    @MockitoBean
    private PracticeModuleService practiceService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void showcaseReturnsLiveCountsNormalizedCategoriesAndNonPiiCoursesWithoutAuth() throws Exception {
        List<AlgorithmModuleService.AlgorithmSummary> algorithms = List.of(
                new AlgorithmModuleService.AlgorithmSummary(
                        "bubble-sort",
                        "Bubble Sort",
                        AlgorithmCategory.SORTING,
                        "Elementary",
                        PriorityTier.P0,
                        "O(n^2)",
                        "O(1)",
                        false,
                        true,
                        true,
                        1),
                new AlgorithmModuleService.AlgorithmSummary(
                        "binary-search",
                        "Binary Search",
                        AlgorithmCategory.SEARCHING,
                        "Binary Search",
                        PriorityTier.P0,
                        "O(log n)",
                        "O(1)",
                        false,
                        true,
                        null,
                        2),
                new AlgorithmModuleService.AlgorithmSummary(
                        "two-pointers",
                        "Two Pointers",
                        AlgorithmCategory.ARRAYS_TECHNIQUES,
                        "Two Pointers",
                        PriorityTier.P0,
                        "O(n)",
                        "O(1)",
                        false,
                        false,
                        null,
                        3),
                new AlgorithmModuleService.AlgorithmSummary(
                        "stack-array",
                        "Stack (Array)",
                        AlgorithmCategory.LINEAR_DS,
                        "Stack",
                        PriorityTier.P0,
                        "O(1)",
                        "O(n)",
                        true,
                        true,
                        null,
                        4));
        when(algorithmService.listAlgorithms(null, null, null)).thenReturn(algorithms);

        LearningModuleService.CourseSummary courseSummary = new LearningModuleService.CourseSummary(
                UUID.randomUUID(),
                "java-dsa-foundations",
                "Java Data Structures & Algorithms Foundations",
                "Master sorting, searching, linear data structures, trees, and graphs in Java 21.",
                CourseDifficulty.BEGINNER,
                1,
                PublishStatus.PUBLISHED,
                2,
                6,
                0);
        when(learningService.listPublishedCourses(isNull(), isNull(), any()))
                .thenReturn(new PagedResponse<>(0, 20, 1, 1, false, List.of(courseSummary)));
        when(learningService.countPublishedCourses()).thenReturn(3L);
        when(learningService.countPublishedLessons()).thenReturn(24L);
        when(learningService.countDistinctRagSlugs()).thenReturn(212L);
        when(practiceService.countPublishedChallenges()).thenReturn(26L);

        mockMvc.perform(get("/api/v1/public/showcase"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", allOf(containsString("max-age=60"), containsString("public"))))
                .andExpect(jsonPath("$.totalAlgorithms").value(4))
                .andExpect(jsonPath("$.liveTraceCount").value(3))
                .andExpect(jsonPath("$.categoryCount").value(3))
                .andExpect(jsonPath("$.courseCount").value(3))
                .andExpect(jsonPath("$.lessonCount").value(24))
                .andExpect(jsonPath("$.challengeCount").value(26))
                .andExpect(jsonPath("$.ragDocumentCount").value(212))
                .andExpect(jsonPath("$.featuredSlugs[0]").value("bubble-sort"))
                .andExpect(jsonPath("$.featuredSlugs[3]").value("n-queens"))
                .andExpect(jsonPath("$.algorithms.length()").value(4))
                .andExpect(jsonPath("$.courses[0].slug").value("java-dsa-foundations"))
                .andExpect(jsonPath("$.courses[0].topicCount").value(2))
                .andExpect(jsonPath("$.courses[0].lessonCount").value(6))
                .andExpect(jsonPath("$.courses[0].completedLessonCount").doesNotExist())
                .andExpect(jsonPath("$.courses[0].id").doesNotExist());
    }

    @Test
    void tracePreviewAllowsBubbleSortAndKmpWithoutAuth() throws Exception {
        AlgorithmModuleService.TraceResponse bubbleResponse = new AlgorithmModuleService.TraceResponse(
                "bubble-sort",
                "public static void bubbleSort(int[] arr) {}",
                1,
                List.of(new AlgorithmModuleService.TraceStep(
                        0,
                        AlgorithmModuleService.TraceOperationType.DONE,
                        1,
                        Map.of("array", List.of(1, 2, 4)),
                        Map.of(),
                        "Sorted",
                        new AlgorithmModuleService.TraceMetrics(2, 1, 1))));
        when(algorithmService.generateTrace(eq("bubble-sort"), any())).thenReturn(bubbleResponse);

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "bubble-sort", "arrayInput": [4, 1, 2] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithmSlug").value("bubble-sort"))
                .andExpect(jsonPath("$.totalSteps").value(1));

        AlgorithmModuleService.TraceResponse kmpResponse = new AlgorithmModuleService.TraceResponse(
                "kmp-pattern-matching",
                "public static int kmp(String text, String pattern) { return 0; }",
                1,
                List.of(new AlgorithmModuleService.TraceStep(
                        0,
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        1,
                        Map.of("text", "ababcabcabababd", "pattern", "ababd"),
                        Map.of(),
                        "Matched",
                        new AlgorithmModuleService.TraceMetrics(5, 0, 1))));
        when(algorithmService.generateTrace(eq("kmp-pattern-matching"), any())).thenReturn(kmpResponse);

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "kmp-pattern-matching", "textInput": "ababcabcabababd", "patternInput": "ababd" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithmSlug").value("kmp-pattern-matching"))
                .andExpect(jsonPath("$.totalSteps").value(1));

        AlgorithmModuleService.TraceResponse knapsackResponse = new AlgorithmModuleService.TraceResponse(
                "zero-one-knapsack",
                "public static int knapsack01(int[] weights, int[] values, int capacity) { return 0; }",
                1,
                List.of(new AlgorithmModuleService.TraceStep(
                        0,
                        AlgorithmModuleService.TraceOperationType.DONE,
                        1,
                        Map.of("rows", List.of("0", "I1"), "cols", List.of("0", "1"), "cells", List.of(List.of(0, 0), List.of(0, 1))),
                        Map.of("maxValue", 1),
                        "Optimal value 1",
                        new AlgorithmModuleService.TraceMetrics(2, 0, 1))));
        when(algorithmService.generateTrace(eq("zero-one-knapsack"), any())).thenReturn(knapsackResponse);

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "zero-one-knapsack", "arrayInput": [1, 3], "valuesInput": [1, 4], "targetValue": 4 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithmSlug").value("zero-one-knapsack"))
                .andExpect(jsonPath("$.totalSteps").value(1));

        AlgorithmModuleService.TraceResponse nQueensResponse = new AlgorithmModuleService.TraceResponse(
                "n-queens",
                "public static List<List<String>> solveNQueens(int n) { return List.of(); }",
                1,
                List.of(new AlgorithmModuleService.TraceStep(
                        0,
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        1,
                        Map.of("n", 4, "board", List.of(".Q..", "...Q", "Q...", "..Q.")),
                        Map.of("solutionsCount", 1),
                        "Solved 4-Queens",
                        new AlgorithmModuleService.TraceMetrics(4, 0, 1))));
        when(algorithmService.generateTrace(eq("n-queens"), any())).thenReturn(nQueensResponse);

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "n-queens", "targetValue": 4 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.algorithmSlug").value("n-queens"))
                .andExpect(jsonPath("$.totalSteps").value(1));
    }

    @Test
    void tracePreviewPropagates400InvalidInputFromAlgorithmGenerator() throws Exception {
        when(algorithmService.generateTrace(eq("n-queens"), any()))
                .thenThrow(ApiException.badRequest("INVALID_INPUT", "N-Queens board size n must be between 4 and 6"));

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "n-queens", "targetValue": 99 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("N-Queens board size n must be between 4 and 6"));
    }

    @Test
    void tracePreviewRejectsNonAllowlistedSlugsWith403() throws Exception {
        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "dijkstra" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PREVIEW_NOT_ALLOWED"));

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "tim-sort", "arrayInput": [3, 1, 2] }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PREVIEW_NOT_ALLOWED"));

        verifyNoInteractions(algorithmService);
    }

    @Test
    void tracePreviewRejectsInvalidSlugAndOversizedInputsWith400() throws Exception {
        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "slug": "INVALID_SLUG!" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        String oversizedArray = IntStream.rangeClosed(1, 31)
                .mapToObj(Integer::toString)
                .collect(java.util.stream.Collectors.joining(",", "[", "]"));

        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"bubble-sort\",\"arrayInput\":" + oversizedArray + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        String oversizedText = "a".repeat(65);
        mockMvc.perform(post("/api/v1/public/trace-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"kmp-pattern-matching\",\"textInput\":\"" + oversizedText + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(algorithmService);
    }

    @Test
    void nonPermittedPublicAndProtectedPathsStillRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/public/trace-preview"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(post("/api/v1/public/showcase"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
