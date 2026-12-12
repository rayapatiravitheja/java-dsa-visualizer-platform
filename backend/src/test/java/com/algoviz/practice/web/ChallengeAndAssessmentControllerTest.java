package com.algoviz.practice.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.algoviz.practice.api.PracticeModuleService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AssessmentController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class ChallengeAndAssessmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PracticeModuleService practiceService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void quizDetailEndpointWithholdsCorrectOptionIdsPreSubmission() throws Exception {
        when(jwtService.parseAccessToken("jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));
        PracticeModuleService.QuizDetailResponse quiz = new PracticeModuleService.QuizDetailResponse(
                UUID.randomUUID(),
                "sorting-quiz",
                "Sorting Basics",
                "Test your knowledge",
                70,
                List.of(new PracticeModuleService.QuizQuestionView(
                        UUID.randomUUID(),
                        1,
                        "What is Bubble Sort worst-case complexity?",
                        List.of(
                                new PracticeModuleService.QuizOption("a", "O(n^2)"),
                                new PracticeModuleService.QuizOption("b", "O(n log n)")))));
        when(practiceService.getQuizBySlug("sorting-quiz")).thenReturn(quiz);

        mockMvc.perform(get("/api/v1/assessments/sorting-quiz").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].correctOptionId").doesNotExist())
                .andExpect(jsonPath("$.questions[0].explanationMarkdown").doesNotExist());
    }
}
