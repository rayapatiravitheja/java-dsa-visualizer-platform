package com.algoviz.analytics.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AnalyticsModuleService {

    record RecentActivityItem(String type, String title, Instant timestamp) {}

    record StudentProgressSummaryResponse(
            long completedLessons,
            long totalLessons,
            long solvedChallenges,
            long totalChallenges,
            List<RecentActivityItem> recentActivities) {}

    record TopicMasteryItem(
            String topicSlug,
            String topicTitle,
            double masteryPct,
            double lessonsPct,
            double challengesPct,
            Double quizBestPct) {}

    record TopicRecommendation(
            String topicSlug, String topicTitle, String reason, double currentMasteryPct) {}

    record CohortAnalyticsResponse(
            long totalStudents,
            double averageLessonCompletionPct,
            double challengeAcceptanceRatePct,
            double averageQuizScorePct) {}

    StudentProgressSummaryResponse getMyProgressSummary(UUID userId);

    List<TopicMasteryItem> getMyTopicMastery(UUID userId);

    List<TopicRecommendation> getMyRecommendations(UUID userId);

    CohortAnalyticsResponse getCohortAnalytics();
}
