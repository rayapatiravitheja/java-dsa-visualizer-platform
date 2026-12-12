package com.algoviz.instructor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.instructor.api.InstructorModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.practice.domain.ChallengeDifficulty;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InstructorServiceTest {

    @Mock
    private LearningModuleService learningService;

    @Mock
    private PracticeModuleService practiceService;

    @Mock
    private AnalyticsModuleService analyticsService;

    @Mock
    private AiModuleService aiService;

    private InstructorModuleService instructorService;

    @BeforeEach
    void setUp() {
        instructorService = new InstructorServiceImpl(learningService, practiceService, analyticsService, aiService);
    }

    @Test
    void createAndPublishCourseDelegatesToLearningServiceAndEvictsAiCacheOnPublish() {
        UUID actorId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        LearningModuleService.UpsertCourseRequest req = new LearningModuleService.UpsertCourseRequest(
                "graphs-101", "Graphs 101", "Graph algorithms", CourseDifficulty.INTERMEDIATE, 2);
        LearningModuleService.CourseSummary draft = new LearningModuleService.CourseSummary(
                courseId, "graphs-101", "Graphs 101", "Graph algorithms", CourseDifficulty.INTERMEDIATE, 2,
                PublishStatus.DRAFT, 0, 0, 0);
        LearningModuleService.CourseSummary published = new LearningModuleService.CourseSummary(
                courseId, "graphs-101", "Graphs 101", "Graph algorithms", CourseDifficulty.INTERMEDIATE, 2,
                PublishStatus.PUBLISHED, 0, 0, 0);

        when(learningService.createCourse(actorId, req)).thenReturn(draft);
        when(learningService.setCoursePublishStatus(courseId, PublishStatus.PUBLISHED)).thenReturn(published);

        assertThat(instructorService.createCourse(actorId, req).status()).isEqualTo(PublishStatus.DRAFT);
        assertThat(instructorService.setCoursePublishStatus(courseId, PublishStatus.PUBLISHED).status())
                .isEqualTo(PublishStatus.PUBLISHED);
        verify(aiService).evictResponseCache();
    }

    @Test
    void updateLessonAndChallengeEvictAiResponseCache() {
        UUID lessonId = UUID.randomUUID();
        UUID topicId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();

        LearningModuleService.UpsertLessonRequest lessonReq = new LearningModuleService.UpsertLessonRequest(
                topicId, "bfs-intro", "BFS Intro", "Markdown", "O(V+E)", "O(V)", "class Main {}", "bfs", 1);
        when(learningService.updateLesson(lessonId, lessonReq))
                .thenReturn(new LearningModuleService.LessonDetailResponse(
                        lessonId, topicId, "bfs-intro", "BFS Intro", "Markdown", "O(V+E)", "O(V)",
                        "class Main {}", "bfs", PublishStatus.DRAFT, false));

        PracticeModuleService.UpsertChallengeRequest chalReq = new PracticeModuleService.UpsertChallengeRequest(
                topicId,
                "bfs-shortest",
                "BFS Shortest Path",
                "Desc",
                ChallengeDifficulty.MEDIUM,
                "class Solution {}",
                "int shortest()",
                3000,
                256,
                List.of(new PracticeModuleService.TestCaseInput(1, "1", "1", false, null)));
        when(practiceService.updateChallenge(challengeId, chalReq))
                .thenReturn(new PracticeModuleService.InstructorChallengeResponse(
                        challengeId, "bfs-shortest", "BFS Shortest Path", PublishStatus.DRAFT, 1));

        instructorService.updateLesson(lessonId, lessonReq);
        instructorService.updateChallenge(challengeId, chalReq);

        verify(aiService, org.mockito.Mockito.times(2)).evictResponseCache();
    }

    @Test
    void cohortAnalyticsDelegatesToAnalyticsService() {
        AnalyticsModuleService.CohortAnalyticsResponse expected =
                new AnalyticsModuleService.CohortAnalyticsResponse(40, 62.5, 55.0, 78.0);
        when(analyticsService.getCohortAnalytics()).thenReturn(expected);

        assertThat(instructorService.getCohortAnalytics()).isEqualTo(expected);
    }
}
