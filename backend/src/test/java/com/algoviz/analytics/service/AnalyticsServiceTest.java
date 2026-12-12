package com.algoviz.analytics.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.practice.domain.SubmissionVerdict;
import com.algoviz.user.api.UserModuleService;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private LearningModuleService learningService;

    @Mock
    private PracticeModuleService practiceService;

    @Mock
    private UserModuleService userService;

    private AnalyticsServiceImpl analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsServiceImpl(learningService, practiceService, userService);
    }

    @Test
    void newStudentSummaryHandlesZeroActivityWithoutDivideByZero() {
        UUID userId = UUID.randomUUID();
        when(learningService.countCompletedLessons(userId)).thenReturn(0L);
        when(learningService.countPublishedLessons()).thenReturn(0L);
        when(practiceService.findSolvedChallengeIdsByUser(userId)).thenReturn(Set.of());
        when(practiceService.countPublishedChallenges()).thenReturn(0L);
        when(learningService.findRecentCompletions(userId)).thenReturn(List.of());
        when(practiceService.findRecentSubmissions(userId)).thenReturn(List.of());

        AnalyticsModuleService.StudentProgressSummaryResponse summary = analyticsService.getMyProgressSummary(userId);

        assertThat(summary.completedLessons()).isZero();
        assertThat(summary.solvedChallenges()).isZero();
        assertThat(summary.recentActivities()).isEmpty();
    }

    @Test
    void summarySortsRecentActivitiesDescendingAndTopicMasteryReweightsWhenQuizMissing() {
        UUID userId = UUID.randomUUID();
        UUID topic1 = UUID.randomUUID();
        UUID topic2 = UUID.randomUUID();
        UUID lesson1 = UUID.randomUUID();
        UUID lesson2 = UUID.randomUUID();
        UUID challenge1 = UUID.randomUUID();

        when(learningService.countCompletedLessons(userId)).thenReturn(1L);
        when(learningService.countPublishedLessons()).thenReturn(2L);
        when(practiceService.findSolvedChallengeIdsByUser(userId)).thenReturn(Set.of(challenge1));
        when(practiceService.countPublishedChallenges()).thenReturn(1L);
        when(learningService.findRecentCompletions(userId))
                .thenReturn(List.of(new LearningModuleService.RecentLessonCompletion(
                        "Bubble Sort", Instant.parse("2026-12-06T10:00:00Z"))));
        when(practiceService.findRecentSubmissions(userId))
                .thenReturn(List.of(new PracticeModuleService.RecentSubmissionActivity(
                        "Two Sum", SubmissionVerdict.ACCEPTED, Instant.parse("2026-12-06T12:00:00Z"))));

        AnalyticsModuleService.StudentProgressSummaryResponse summary = analyticsService.getMyProgressSummary(userId);
        assertThat(summary.recentActivities()).hasSize(2);
        assertThat(summary.recentActivities().get(0).type()).isEqualTo("CHALLENGE_ACCEPTED");

        when(learningService.findCompletedLessonIdsByUser(userId)).thenReturn(Set.of(lesson1));
        when(learningService.listPublishedTopicsWithLessons())
                .thenReturn(List.of(
                        new LearningModuleService.TopicSnapshot(topic1, "sorting", "Sorting", List.of(lesson1)),
                        new LearningModuleService.TopicSnapshot(topic2, "trees", "Trees", List.of(lesson2))));
        when(practiceService.findPublishedChallengeIdsByTopic(topic1)).thenReturn(List.of(challenge1));
        when(practiceService.findPublishedChallengeIdsByTopic(topic2)).thenReturn(List.of());
        when(practiceService.findBestQuizScorePctForTopic(userId, topic1)).thenReturn(null);
        when(practiceService.findBestQuizScorePctForTopic(userId, topic2)).thenReturn(50.0);

        List<AnalyticsModuleService.TopicMasteryItem> mastery = analyticsService.getMyTopicMastery(userId);
        assertThat(mastery).hasSize(2);
        assertThat(mastery.get(0).masteryPct()).isEqualTo(100.0);
        assertThat(mastery.get(1).masteryPct()).isEqualTo(25.0);

        List<AnalyticsModuleService.TopicRecommendation> recs = analyticsService.getMyRecommendations(userId);
        assertThat(recs).hasSize(1);
        assertThat(recs.get(0).topicSlug()).isEqualTo("trees");
    }

    @Test
    void cohortAnalyticsHandlesZeroStudentsSafely() {
        when(userService.countStudents()).thenReturn(0L);
        when(learningService.countPublishedLessons()).thenReturn(5L);
        when(learningService.countTotalCompletionsAcrossUsers()).thenReturn(0L);
        when(practiceService.countTotalSubmissions()).thenReturn(0L);
        when(practiceService.countAcceptedSubmissions()).thenReturn(0L);
        when(practiceService.findAverageQuizScorePct()).thenReturn(null);

        AnalyticsModuleService.CohortAnalyticsResponse cohort = analyticsService.getCohortAnalytics();

        assertThat(cohort.totalStudents()).isZero();
        assertThat(cohort.averageLessonCompletionPct()).isZero();
        assertThat(cohort.challengeAcceptanceRatePct()).isZero();
        assertThat(cohort.averageQuizScorePct()).isZero();
    }

    @Test
    void summaryMergesQuizAttemptsAndMasteryCountsUnattemptedPublishedQuizAsZero() {
        UUID userId = UUID.randomUUID();
        UUID topic1 = UUID.randomUUID();
        UUID lesson1 = UUID.randomUUID();
        UUID challenge1 = UUID.randomUUID();

        when(learningService.countCompletedLessons(userId)).thenReturn(1L);
        when(learningService.countPublishedLessons()).thenReturn(1L);
        when(practiceService.findSolvedChallengeIdsByUser(userId)).thenReturn(Set.of(challenge1));
        when(practiceService.countPublishedChallenges()).thenReturn(1L);
        when(learningService.findRecentCompletions(userId)).thenReturn(List.of());
        when(practiceService.findRecentSubmissions(userId)).thenReturn(List.of());
        when(practiceService.findRecentQuizAttempts(userId))
                .thenReturn(List.of(new PracticeModuleService.RecentQuizActivity(
                        "Sorting Quiz", true, 90, Instant.parse("2026-12-09T14:00:00Z"))));

        AnalyticsModuleService.StudentProgressSummaryResponse summary = analyticsService.getMyProgressSummary(userId);
        assertThat(summary.recentActivities()).hasSize(1);
        assertThat(summary.recentActivities().get(0).type()).isEqualTo("QUIZ_PASSED");
        assertThat(summary.recentActivities().get(0).title()).isEqualTo("Sorting Quiz (90%)");

        when(learningService.findCompletedLessonIdsByUser(userId)).thenReturn(Set.of(lesson1));
        when(learningService.listPublishedTopicsWithLessons())
                .thenReturn(List.of(new LearningModuleService.TopicSnapshot(
                        topic1, "sorting-and-searching", "Sorting & Searching", List.of(lesson1))));
        when(practiceService.findPublishedChallengeIdsByTopic(topic1)).thenReturn(List.of(challenge1));
        when(practiceService.findBestQuizScorePctForTopic(userId, topic1)).thenReturn(null);
        when(practiceService.hasPublishedQuizForTopic(topic1)).thenReturn(true);

        List<AnalyticsModuleService.TopicMasteryItem> mastery = analyticsService.getMyTopicMastery(userId);
        assertThat(mastery).hasSize(1);
        assertThat(mastery.get(0).masteryPct()).isEqualTo(70.0);

        List<AnalyticsModuleService.TopicRecommendation> recs = analyticsService.getMyRecommendations(userId);
        assertThat(recs).hasSize(1);
        assertThat(recs.get(0).reason()).contains("MCQ assessment");
    }
}
