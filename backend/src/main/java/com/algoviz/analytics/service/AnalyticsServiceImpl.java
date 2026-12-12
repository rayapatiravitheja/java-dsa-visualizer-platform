package com.algoviz.analytics.service;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.user.api.UserModuleService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements AnalyticsModuleService {

    private final LearningModuleService learningService;
    private final PracticeModuleService practiceService;
    private final UserModuleService userService;

    public AnalyticsServiceImpl(
            LearningModuleService learningService,
            PracticeModuleService practiceService,
            UserModuleService userService) {
        this.learningService = learningService;
        this.practiceService = practiceService;
        this.userService = userService;
    }

    @Override
    public StudentProgressSummaryResponse getMyProgressSummary(UUID userId) {
        long completedLessons = learningService.countCompletedLessons(userId);
        long totalLessons = learningService.countPublishedLessons();
        long solvedChallenges = practiceService.findSolvedChallengeIdsByUser(userId).size();
        long totalChallenges = practiceService.countPublishedChallenges();

        List<RecentActivityItem> recent = new ArrayList<>();
        learningService
                .findRecentCompletions(userId)
                .forEach(c -> recent.add(new RecentActivityItem("LESSON_COMPLETED", c.title(), c.timestamp())));
        practiceService
                .findRecentSubmissions(userId)
                .forEach(s -> recent.add(new RecentActivityItem(
                        "CHALLENGE_" + s.verdict().name(), s.title(), s.timestamp())));
        practiceService
                .findRecentQuizAttempts(userId)
                .forEach(q -> recent.add(new RecentActivityItem(
                        q.passed() ? "QUIZ_PASSED" : "QUIZ_ATTEMPTED",
                        q.title() + " (" + q.scorePct() + "%)",
                        q.timestamp())));
        recent.sort(Comparator.comparing(RecentActivityItem::timestamp).reversed());

        return new StudentProgressSummaryResponse(
                completedLessons,
                totalLessons,
                solvedChallenges,
                totalChallenges,
                recent.stream().limit(10).toList());
    }

    @Override
    public List<TopicMasteryItem> getMyTopicMastery(UUID userId) {
        Set<UUID> completedLessons = learningService.findCompletedLessonIdsByUser(userId);
        Set<UUID> solvedChallenges = practiceService.findSolvedChallengeIdsByUser(userId);
        List<LearningModuleService.TopicSnapshot> topics = learningService.listPublishedTopicsWithLessons();

        return topics.stream()
                .map(t -> {
                    double lessonsPct = t.publishedLessonIds().isEmpty()
                            ? 0.0
                            : (t.publishedLessonIds().stream().filter(completedLessons::contains).count() * 100.0)
                                    / t.publishedLessonIds().size();
                    List<UUID> topicChallenges = practiceService.findPublishedChallengeIdsByTopic(t.id());
                    double challengesPct = topicChallenges.isEmpty()
                            ? 0.0
                            : (topicChallenges.stream().filter(solvedChallenges::contains).count() * 100.0)
                                    / topicChallenges.size();
                    Double quizBestPct = practiceService.findBestQuizScorePctForTopic(userId, t.id());
                    boolean hasQuizzes = quizBestPct != null || practiceService.hasPublishedQuizForTopic(t.id());
                    double mastery = computeMastery(
                            lessonsPct,
                            !t.publishedLessonIds().isEmpty(),
                            challengesPct,
                            !topicChallenges.isEmpty(),
                            quizBestPct,
                            hasQuizzes);
                    return new TopicMasteryItem(
                            t.slug(), t.title(), round1(mastery), round1(lessonsPct), round1(challengesPct), quizBestPct);
                })
                .toList();
    }

    @Override
    public List<TopicRecommendation> getMyRecommendations(UUID userId) {
        return getMyTopicMastery(userId).stream()
                .filter(t -> t.masteryPct() < 100.0)
                .sorted(Comparator.comparingDouble(TopicMasteryItem::masteryPct))
                .limit(3)
                .map(t -> new TopicRecommendation(
                        t.topicSlug(),
                        t.topicTitle(),
                        buildRecommendationReason(t),
                        t.masteryPct()))
                .toList();
    }

    private String buildRecommendationReason(TopicMasteryItem item) {
        if (item.lessonsPct() < 100.0) {
            return "Complete remaining lessons in " + item.topicTitle();
        }
        if (item.challengesPct() < 100.0) {
            return "Solve remaining coding challenges in " + item.topicTitle();
        }
        return "Take or improve the topic MCQ assessment in " + item.topicTitle();
    }

    @Override
    public CohortAnalyticsResponse getCohortAnalytics() {
        long students = userService.countStudents();
        long publishedLessons = learningService.countPublishedLessons();
        long totalCompletions = learningService.countTotalCompletionsAcrossUsers();
        double avgLessonPct = (students == 0 || publishedLessons == 0)
                ? 0.0
                : Math.min(100.0, (totalCompletions * 100.0) / (students * publishedLessons));

        long totalSubmissions = practiceService.countTotalSubmissions();
        long acceptedSubmissions = practiceService.countAcceptedSubmissions();
        double acceptanceRate = totalSubmissions == 0 ? 0.0 : (acceptedSubmissions * 100.0) / totalSubmissions;

        Double avgQuiz = practiceService.findAverageQuizScorePct();
        return new CohortAnalyticsResponse(
                students, round1(avgLessonPct), round1(acceptanceRate), avgQuiz == null ? 0.0 : round1(avgQuiz));
    }

    private double computeMastery(
            double lessonsPct,
            boolean hasLessons,
            double challengesPct,
            boolean hasChallenges,
            Double quizPct,
            boolean hasQuizzes) {
        double weightSum = 0.0;
        double weightedTotal = 0.0;
        if (hasLessons) {
            weightSum += 0.3;
            weightedTotal += lessonsPct * 0.3;
        }
        if (hasChallenges) {
            weightSum += 0.4;
            weightedTotal += challengesPct * 0.4;
        }
        if (hasQuizzes) {
            weightSum += 0.3;
            weightedTotal += (quizPct != null ? quizPct : 0.0) * 0.3;
        }
        return weightSum == 0.0 ? 0.0 : weightedTotal / weightSum;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
