package com.algoviz.core.web;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.core.exception.ApiException;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.practice.api.PracticeModuleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/public")
public class PublicShowcaseController {

    private static final List<String> FEATURED_SLUGS =
            List.of("bubble-sort", "kmp-pattern-matching", "zero-one-knapsack", "n-queens");
    private static final Set<String> PREVIEW_ALLOWED_SLUGS = Set.copyOf(FEATURED_SLUGS);

    private final AlgorithmModuleService algorithmService;
    private final LearningModuleService learningService;
    private final PracticeModuleService practiceService;

    public PublicShowcaseController(
            AlgorithmModuleService algorithmService,
            LearningModuleService learningService,
            PracticeModuleService practiceService) {
        this.algorithmService = algorithmService;
        this.learningService = learningService;
        this.practiceService = practiceService;
    }

    public record PublicCourseSummary(
            String slug,
            String title,
            String description,
            CourseDifficulty difficulty,
            int topicCount,
            int lessonCount) {}

    public record PublicShowcaseResponse(
            long totalAlgorithms,
            long liveTraceCount,
            int categoryCount,
            long courseCount,
            long lessonCount,
            long challengeCount,
            long ragDocumentCount,
            List<String> featuredSlugs,
            List<AlgorithmModuleService.AlgorithmSummary> algorithms,
            List<PublicCourseSummary> courses) {}

    public record PublicTracePreviewRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @Size(min = 1, max = 30) List<@NotNull @Min(-9999) @Max(9999) Integer> arrayInput,
            Integer targetValue,
            @Size(max = 64) String textInput,
            @Size(max = 32) String patternInput,
            @Size(min = 1, max = 30) List<@NotNull @Min(0) @Max(9999) Integer> valuesInput) {}

    @GetMapping("/showcase")
    public ResponseEntity<PublicShowcaseResponse> getShowcase() {
        List<AlgorithmModuleService.AlgorithmSummary> algorithms = algorithmService.listAlgorithms(null, null, null);
        long liveTraceCount = algorithms.stream()
                .filter(AlgorithmModuleService.AlgorithmSummary::traceSupported)
                .count();
        int categoryCount = (int) algorithms.stream()
                .map(AlgorithmModuleService.AlgorithmSummary::category)
                .map(PublicShowcaseController::normalizeCategory)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        PagedResponse<LearningModuleService.CourseSummary> publishedCourses = learningService.listPublishedCourses(
                null, null, PageRequest.of(0, 20, Sort.by("sortOrder").ascending()));
        List<PublicCourseSummary> courses = publishedCourses.items().stream()
                .map(c -> new PublicCourseSummary(
                        c.slug(), c.title(), c.description(), c.difficulty(), c.topicCount(), c.lessonCount()))
                .toList();

        PublicShowcaseResponse response = new PublicShowcaseResponse(
                algorithms.size(),
                liveTraceCount,
                categoryCount,
                learningService.countPublishedCourses(),
                learningService.countPublishedLessons(),
                practiceService.countPublishedChallenges(),
                learningService.countDistinctRagSlugs(),
                FEATURED_SLUGS,
                algorithms,
                courses);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(response);
    }

    @PostMapping("/trace-preview")
    public AlgorithmModuleService.TraceResponse previewTrace(@Valid @RequestBody PublicTracePreviewRequest request) {
        if (!PREVIEW_ALLOWED_SLUGS.contains(request.slug())) {
            throw ApiException.forbidden(
                    "PREVIEW_NOT_ALLOWED", "Public trace preview is restricted to showcase algorithms.");
        }
        return algorithmService.generateTrace(
                request.slug(),
                new AlgorithmModuleService.TraceRequest(
                        request.arrayInput(),
                        request.targetValue(),
                        null,
                        request.textInput(),
                        request.patternInput(),
                        request.valuesInput()));
    }

    private static AlgorithmCategory normalizeCategory(AlgorithmCategory category) {
        if (category == null) {
            return null;
        }
        return switch (category) {
            case SEARCHING -> AlgorithmCategory.ARRAYS_TECHNIQUES;
            case LINEAR_DS -> AlgorithmCategory.STACK_QUEUE;
            default -> category;
        };
    }
}
