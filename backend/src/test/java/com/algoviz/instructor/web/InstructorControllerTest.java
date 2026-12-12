package com.algoviz.instructor.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.exception.ApiException;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.instructor.api.InstructorModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InstructorController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class InstructorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InstructorModuleService instructorService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void studentRoleIsRejectedWith403ForbiddenAcrossInstructorEndpoints() throws Exception {
        when(jwtService.parseAccessToken("student-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));

        mockMvc.perform(get("/api/v1/instructor/courses").header("Authorization", "Bearer student-jwt"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/instructor/analytics/cohort").header("Authorization", "Bearer student-jwt"))
                .andExpect(status().isForbidden());
    }

    @Test
    void instructorCanCreatePublishCoursesLessonsChallengesAssessmentsAndReadCohortAnalytics() throws Exception {
        UUID actorId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID topicId = UUID.randomUUID();
        UUID lessonId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        UUID quizId = UUID.randomUUID();

        when(jwtService.parseAccessToken("instr-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(actorId, "prof_ada", "INSTRUCTOR")));

        LearningModuleService.CourseSummary courseSummary = new LearningModuleService.CourseSummary(
                courseId, "trees", "Trees", "Tree DS", CourseDifficulty.INTERMEDIATE, 1, PublishStatus.DRAFT, 0, 0, 0);
        when(instructorService.listCourses(PageRequest.of(0, 20, Sort.by("sortOrder").ascending())))
                .thenReturn(new PagedResponse<>(0, 20, 1, 1, false, List.of(courseSummary)));
        when(instructorService.createCourse(eq(actorId), any())).thenReturn(courseSummary);
        when(instructorService.setCoursePublishStatus(courseId, PublishStatus.PUBLISHED))
                .thenReturn(new LearningModuleService.CourseSummary(
                        courseId, "trees", "Trees", "Tree DS", CourseDifficulty.INTERMEDIATE, 1,
                        PublishStatus.PUBLISHED, 0, 0, 0));

        when(instructorService.createTopic(any()))
                .thenReturn(new LearningModuleService.TopicWithLessons(
                        topicId, "bst", "BST", "Binary Search Tree", 1, List.of()));
        when(instructorService.createLesson(eq(actorId), any()))
                .thenReturn(new LearningModuleService.LessonDetailResponse(
                        lessonId, topicId, "bst-insert", "BST Insert", "Content", "O(h)", "O(h)",
                        "class Main {}", "bst", PublishStatus.DRAFT, false));

        when(instructorService.createChallenge(eq(actorId), any()))
                .thenReturn(new PracticeModuleService.InstructorChallengeResponse(
                        challengeId, "validate-bst", "Validate BST", PublishStatus.DRAFT, 1));
        when(instructorService.setChallengePublishStatus(challengeId, PublishStatus.PUBLISHED))
                .thenThrow(ApiException.badRequest("PUBLIC_TEST_REQUIRED", "Need public test"));

        when(instructorService.createAssessment(eq(actorId), any()))
                .thenReturn(new PracticeModuleService.QuizSummaryResponse(
                        quizId, "bst-quiz", "BST Quiz", 70, PublishStatus.DRAFT));
        when(instructorService.setAssessmentPublishStatus(quizId, PublishStatus.PUBLISHED))
                .thenReturn(new PracticeModuleService.QuizSummaryResponse(
                        quizId, "bst-quiz", "BST Quiz", 70, PublishStatus.PUBLISHED));

        when(instructorService.getCohortAnalytics())
                .thenReturn(new AnalyticsModuleService.CohortAnalyticsResponse(12, 75.0, 68.0, 82.0));

        mockMvc.perform(get("/api/v1/instructor/courses").header("Authorization", "Bearer instr-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].slug").value("trees"));

        mockMvc.perform(post("/api/v1/instructor/courses")
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "slug": "trees",
                                  "title": "Trees",
                                  "description": "Tree DS",
                                  "difficulty": "INTERMEDIATE",
                                  "sortOrder": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"));

        mockMvc.perform(patch("/api/v1/instructor/courses/{id}/publish", courseId)
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mockMvc.perform(post("/api/v1/instructor/topics")
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": "%s",
                                  "slug": "bst",
                                  "title": "BST",
                                  "description": "Binary Search Tree",
                                  "sortOrder": 1
                                }
                                """.formatted(courseId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("bst"));

        mockMvc.perform(post("/api/v1/instructor/lessons")
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topicId": "%s",
                                  "slug": "bst-insert",
                                  "title": "BST Insert",
                                  "contentMarkdown": "Content",
                                  "referenceJavaCode": "class Main {}",
                                  "sortOrder": 1
                                }
                                """.formatted(topicId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("bst-insert"));

        mockMvc.perform(post("/api/v1/instructor/challenges")
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topicId": "%s",
                                  "slug": "validate-bst",
                                  "title": "Validate BST",
                                  "descriptionMarkdown": "Check BST",
                                  "difficulty": "MEDIUM",
                                  "starterCode": "class Solution {}",
                                  "methodSignature": "boolean isValid()",
                                  "testCases": [
                                    {"ordinal": 1, "inputPayload": "1", "expectedOutput": "true", "isHidden": true}
                                  ]
                                }
                                """.formatted(topicId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("validate-bst"));

        mockMvc.perform(patch("/api/v1/instructor/challenges/{id}/publish", challengeId)
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PUBLIC_TEST_REQUIRED"));

        mockMvc.perform(post("/api/v1/instructor/assessments")
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topicId": "%s",
                                  "slug": "bst-quiz",
                                  "title": "BST Quiz",
                                  "passingScorePct": 70,
                                  "questions": [
                                    {
                                      "ordinal": 1,
                                      "questionMarkdown": "Inorder traversal?",
                                      "options": [{"id":"a","text":"Sorted"},{"id":"b","text":"Random"}],
                                      "correctOptionId": "a",
                                      "explanationMarkdown": "BST property"
                                    }
                                  ]
                                }
                                """.formatted(topicId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("bst-quiz"));

        mockMvc.perform(patch("/api/v1/instructor/assessments/{id}/publish", quizId)
                        .header("Authorization", "Bearer instr-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/instructor/analytics/cohort").header("Authorization", "Bearer instr-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(12));

        // Verify ADMIN role is also permitted
        when(jwtService.parseAccessToken("admin-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "root", "ADMIN")));
        when(instructorService.updateTopic(eq(topicId), any()))
                .thenReturn(new LearningModuleService.TopicWithLessons(
                        topicId, "bst", "BST Updated", "Desc", 1, List.of()));
        mockMvc.perform(put("/api/v1/instructor/topics/{id}", topicId)
                        .header("Authorization", "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": "%s",
                                  "slug": "bst",
                                  "title": "BST Updated",
                                  "description": "Desc",
                                  "sortOrder": 1
                                }
                                """.formatted(courseId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("BST Updated"));
    }
}
