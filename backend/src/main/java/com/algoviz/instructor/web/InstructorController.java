package com.algoviz.instructor.web;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.instructor.api.InstructorModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.practice.api.PracticeModuleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/instructor")
@PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
public class InstructorController {

    private final InstructorModuleService instructorService;

    public InstructorController(InstructorModuleService instructorService) {
        this.instructorService = instructorService;
    }

    @GetMapping("/courses")
    public PagedResponse<LearningModuleService.CourseSummary> listCourses(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return instructorService.listCourses(
                PageRequest.of(page, size, Sort.by("sortOrder").ascending()));
    }

    @PostMapping("/courses")
    public ResponseEntity<LearningModuleService.CourseSummary> createCourse(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody LearningModuleService.UpsertCourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(instructorService.createCourse(principal.userId(), request));
    }

    @PutMapping("/courses/{id}")
    public LearningModuleService.CourseSummary updateCourse(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.UpsertCourseRequest request) {
        return instructorService.updateCourse(id, request);
    }

    @PatchMapping("/courses/{id}/publish")
    public LearningModuleService.CourseSummary setCoursePublishStatus(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.PublishStatusRequest request) {
        return instructorService.setCoursePublishStatus(id, request.status());
    }

    @PostMapping("/topics")
    public ResponseEntity<LearningModuleService.TopicWithLessons> createTopic(
            @Valid @RequestBody LearningModuleService.UpsertTopicRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(instructorService.createTopic(request));
    }

    @PutMapping("/topics/{id}")
    public LearningModuleService.TopicWithLessons updateTopic(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.UpsertTopicRequest request) {
        return instructorService.updateTopic(id, request);
    }

    @PostMapping("/lessons")
    public ResponseEntity<LearningModuleService.LessonDetailResponse> createLesson(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody LearningModuleService.UpsertLessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(instructorService.createLesson(principal.userId(), request));
    }

    @PutMapping("/lessons/{id}")
    public LearningModuleService.LessonDetailResponse updateLesson(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.UpsertLessonRequest request) {
        return instructorService.updateLesson(id, request);
    }

    @PatchMapping("/lessons/{id}/publish")
    public LearningModuleService.LessonDetailResponse setLessonPublishStatus(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.PublishStatusRequest request) {
        return instructorService.setLessonPublishStatus(id, request.status());
    }

    @PostMapping("/challenges")
    public ResponseEntity<PracticeModuleService.InstructorChallengeResponse> createChallenge(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PracticeModuleService.UpsertChallengeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(instructorService.createChallenge(principal.userId(), request));
    }

    @PutMapping("/challenges/{id}")
    public PracticeModuleService.InstructorChallengeResponse updateChallenge(
            @PathVariable UUID id, @Valid @RequestBody PracticeModuleService.UpsertChallengeRequest request) {
        return instructorService.updateChallenge(id, request);
    }

    @PatchMapping("/challenges/{id}/publish")
    public PracticeModuleService.InstructorChallengeResponse setChallengePublishStatus(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.PublishStatusRequest request) {
        return instructorService.setChallengePublishStatus(id, request.status());
    }

    @PostMapping("/assessments")
    public ResponseEntity<PracticeModuleService.QuizSummaryResponse> createAssessment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PracticeModuleService.UpsertQuizRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(instructorService.createAssessment(principal.userId(), request));
    }

    @PutMapping("/assessments/{id}")
    public PracticeModuleService.QuizSummaryResponse updateAssessment(
            @PathVariable UUID id, @Valid @RequestBody PracticeModuleService.UpsertQuizRequest request) {
        return instructorService.updateAssessment(id, request);
    }

    @PatchMapping("/assessments/{id}/publish")
    public PracticeModuleService.QuizSummaryResponse setAssessmentPublishStatus(
            @PathVariable UUID id, @Valid @RequestBody LearningModuleService.PublishStatusRequest request) {
        return instructorService.setAssessmentPublishStatus(id, request.status());
    }

    @GetMapping("/analytics/cohort")
    public AnalyticsModuleService.CohortAnalyticsResponse getCohortAnalytics() {
        return instructorService.getCohortAnalytics();
    }
}
