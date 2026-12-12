package com.algoviz.practice.web;

import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.practice.api.PracticeModuleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/assessments")
public class AssessmentController {

    private final PracticeModuleService practiceService;

    public AssessmentController(PracticeModuleService practiceService) {
        this.practiceService = practiceService;
    }

    @GetMapping("/{slug}")
    public PracticeModuleService.QuizDetailResponse getAssessment(
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug) {
        return practiceService.getQuizBySlug(slug);
    }

    @PostMapping("/{slug}/submit")
    public PracticeModuleService.QuizAttemptResultResponse submitAssessment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @Valid @RequestBody PracticeModuleService.QuizSubmitRequest request) {
        return practiceService.submitQuiz(principal.userId(), slug, request);
    }

    @GetMapping("/{slug}/attempts")
    public PagedResponse<PracticeModuleService.QuizAttemptResultResponse> listAttempts(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return practiceService.listQuizAttempts(principal.userId(), slug, PageRequest.of(page, size));
    }
}
