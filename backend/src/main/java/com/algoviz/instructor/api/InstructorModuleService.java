package com.algoviz.instructor.api;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface InstructorModuleService {

    PagedResponse<LearningModuleService.CourseSummary> listCourses(Pageable pageable);

    LearningModuleService.CourseSummary createCourse(UUID actorId, LearningModuleService.UpsertCourseRequest request);

    LearningModuleService.CourseSummary updateCourse(UUID id, LearningModuleService.UpsertCourseRequest request);

    LearningModuleService.CourseSummary setCoursePublishStatus(UUID id, PublishStatus status);

    LearningModuleService.TopicWithLessons createTopic(LearningModuleService.UpsertTopicRequest request);

    LearningModuleService.TopicWithLessons updateTopic(UUID id, LearningModuleService.UpsertTopicRequest request);

    LearningModuleService.LessonDetailResponse createLesson(
            UUID actorId, LearningModuleService.UpsertLessonRequest request);

    LearningModuleService.LessonDetailResponse updateLesson(UUID id, LearningModuleService.UpsertLessonRequest request);

    LearningModuleService.LessonDetailResponse setLessonPublishStatus(UUID id, PublishStatus status);

    PracticeModuleService.InstructorChallengeResponse createChallenge(
            UUID actorId, PracticeModuleService.UpsertChallengeRequest request);

    PracticeModuleService.InstructorChallengeResponse updateChallenge(
            UUID id, PracticeModuleService.UpsertChallengeRequest request);

    PracticeModuleService.InstructorChallengeResponse setChallengePublishStatus(UUID id, PublishStatus status);

    PracticeModuleService.QuizSummaryResponse createAssessment(
            UUID actorId, PracticeModuleService.UpsertQuizRequest request);

    PracticeModuleService.QuizSummaryResponse updateAssessment(UUID id, PracticeModuleService.UpsertQuizRequest request);

    PracticeModuleService.QuizSummaryResponse setAssessmentPublishStatus(UUID id, PublishStatus status);

    AnalyticsModuleService.CohortAnalyticsResponse getCohortAnalytics();
}
