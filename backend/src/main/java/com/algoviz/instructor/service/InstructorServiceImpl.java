package com.algoviz.instructor.service;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.instructor.api.InstructorModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InstructorServiceImpl implements InstructorModuleService {

    private final LearningModuleService learningService;
    private final PracticeModuleService practiceService;
    private final AnalyticsModuleService analyticsService;
    private final AiModuleService aiService;

    public InstructorServiceImpl(
            LearningModuleService learningService,
            PracticeModuleService practiceService,
            AnalyticsModuleService analyticsService,
            AiModuleService aiService) {
        this.learningService = learningService;
        this.practiceService = practiceService;
        this.analyticsService = analyticsService;
        this.aiService = aiService;
    }

    @Override
    public PagedResponse<LearningModuleService.CourseSummary> listCourses(Pageable pageable) {
        return learningService.listAllCoursesForInstructor(pageable);
    }

    @Override
    @Transactional
    public LearningModuleService.CourseSummary createCourse(
            UUID actorId, LearningModuleService.UpsertCourseRequest request) {
        return learningService.createCourse(actorId, request);
    }

    @Override
    @Transactional
    public LearningModuleService.CourseSummary updateCourse(
            UUID id, LearningModuleService.UpsertCourseRequest request) {
        LearningModuleService.CourseSummary updated = learningService.updateCourse(id, request);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public LearningModuleService.CourseSummary setCoursePublishStatus(UUID id, PublishStatus status) {
        LearningModuleService.CourseSummary updated = learningService.setCoursePublishStatus(id, status);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public LearningModuleService.TopicWithLessons createTopic(LearningModuleService.UpsertTopicRequest request) {
        return learningService.createTopic(request);
    }

    @Override
    @Transactional
    public LearningModuleService.TopicWithLessons updateTopic(
            UUID id, LearningModuleService.UpsertTopicRequest request) {
        LearningModuleService.TopicWithLessons updated = learningService.updateTopic(id, request);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public LearningModuleService.LessonDetailResponse createLesson(
            UUID actorId, LearningModuleService.UpsertLessonRequest request) {
        LearningModuleService.LessonDetailResponse created = learningService.createLesson(actorId, request);
        aiService.evictResponseCache();
        return created;
    }

    @Override
    @Transactional
    public LearningModuleService.LessonDetailResponse updateLesson(
            UUID id, LearningModuleService.UpsertLessonRequest request) {
        LearningModuleService.LessonDetailResponse updated = learningService.updateLesson(id, request);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public LearningModuleService.LessonDetailResponse setLessonPublishStatus(UUID id, PublishStatus status) {
        LearningModuleService.LessonDetailResponse updated = learningService.setLessonPublishStatus(id, status);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public PracticeModuleService.InstructorChallengeResponse createChallenge(
            UUID actorId, PracticeModuleService.UpsertChallengeRequest request) {
        return practiceService.createChallenge(actorId, request);
    }

    @Override
    @Transactional
    public PracticeModuleService.InstructorChallengeResponse updateChallenge(
            UUID id, PracticeModuleService.UpsertChallengeRequest request) {
        PracticeModuleService.InstructorChallengeResponse updated = practiceService.updateChallenge(id, request);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public PracticeModuleService.InstructorChallengeResponse setChallengePublishStatus(UUID id, PublishStatus status) {
        PracticeModuleService.InstructorChallengeResponse updated =
                practiceService.setChallengePublishStatus(id, status);
        aiService.evictResponseCache();
        return updated;
    }

    @Override
    @Transactional
    public PracticeModuleService.QuizSummaryResponse createAssessment(
            UUID actorId, PracticeModuleService.UpsertQuizRequest request) {
        return practiceService.createQuiz(actorId, request);
    }

    @Override
    @Transactional
    public PracticeModuleService.QuizSummaryResponse updateAssessment(
            UUID id, PracticeModuleService.UpsertQuizRequest request) {
        return practiceService.updateQuiz(id, request);
    }

    @Override
    @Transactional
    public PracticeModuleService.QuizSummaryResponse setAssessmentPublishStatus(UUID id, PublishStatus status) {
        return practiceService.setQuizPublishStatus(id, status);
    }

    @Override
    public AnalyticsModuleService.CohortAnalyticsResponse getCohortAnalytics() {
        return analyticsService.getCohortAnalytics();
    }
}
