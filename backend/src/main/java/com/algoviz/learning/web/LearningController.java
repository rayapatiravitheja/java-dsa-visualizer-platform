package com.algoviz.learning.web;

import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1")
public class LearningController {

    private final LearningModuleService learningService;

    public LearningController(LearningModuleService learningService) {
        this.learningService = learningService;
    }

    @GetMapping("/courses")
    public PagedResponse<LearningModuleService.CourseSummary> listCourses(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) CourseDifficulty difficulty) {
        return learningService.listPublishedCourses(
                principal.userId(), difficulty, PageRequest.of(page, size, Sort.by("sortOrder").ascending()));
    }

    @GetMapping("/courses/{slug}")
    public LearningModuleService.CourseDetailResponse getCourse(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug) {
        return learningService.getPublishedCourseBySlug(principal.userId(), slug);
    }

    @GetMapping("/lessons/{slug}")
    public LearningModuleService.LessonDetailResponse getLesson(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug) {
        return learningService.getPublishedLessonBySlug(principal.userId(), slug);
    }

    @PostMapping("/lessons/{lessonId}/complete")
    public LearningModuleService.LessonCompletionResponse completeLesson(
            @AuthenticationPrincipal AuthPrincipal principal, @PathVariable UUID lessonId) {
        return learningService.completeLesson(principal.userId(), lessonId);
    }
}
