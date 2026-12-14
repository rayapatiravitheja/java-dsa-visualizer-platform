package com.algoviz.learning.api;

import com.algoviz.core.web.PagedResponse;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface LearningModuleService {

    record CourseSummary(
            UUID id,
            String slug,
            String title,
            String description,
            CourseDifficulty difficulty,
            int sortOrder,
            PublishStatus status,
            int topicCount,
            int lessonCount,
            int completedLessonCount) {}

    record LessonSummary(
            UUID id,
            String slug,
            String title,
            int sortOrder,
            String linkedAlgorithmSlug,
            boolean completed) {}

    record TopicWithLessons(
            UUID id, String slug, String title, String description, int sortOrder, List<LessonSummary> lessons) {}

    record CourseDetailResponse(CourseSummary course, List<TopicWithLessons> topics) {}

    record LessonDetailResponse(
            UUID id,
            UUID topicId,
            String slug,
            String title,
            String contentMarkdown,
            String timeComplexity,
            String spaceComplexity,
            String referenceJavaCode,
            String linkedAlgorithmSlug,
            PublishStatus status,
            boolean completed) {}

    record LessonCompletionResponse(UUID lessonId, boolean completed, Instant completedAt) {}

    record UpsertCourseRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") @Size(max = 100) String slug,
            @NotBlank @Size(max = 200) String title,
            @NotBlank String description,
            @NotNull CourseDifficulty difficulty,
            @NotNull Integer sortOrder) {}

    record UpsertTopicRequest(
            @NotNull UUID courseId,
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") @Size(max = 100) String slug,
            @NotBlank @Size(max = 200) String title,
            @NotBlank String description,
            @NotNull Integer sortOrder,
            PublishStatus status) {}

    record UpsertLessonRequest(
            @NotNull UUID topicId,
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") @Size(max = 120) String slug,
            @NotBlank @Size(max = 200) String title,
            @NotBlank String contentMarkdown,
            String timeComplexity,
            String spaceComplexity,
            @NotBlank String referenceJavaCode,
            String linkedAlgorithmSlug,
            @NotNull Integer sortOrder) {}

    record PublishStatusRequest(@NotNull PublishStatus status) {}

    record RagChunkDto(UUID id, UUID lessonId, String algorithmSlug, String title, String contentMarkdown) {}

    record UpsertRagDocumentRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") @Size(max = 100) String algorithmSlug,
            @NotBlank @Size(max = 200) String title,
            @NotBlank String contentMarkdown) {}

    record TopicSnapshot(UUID id, String slug, String title, List<UUID> publishedLessonIds) {}

    record RecentLessonCompletion(String title, Instant timestamp) {}

    record LessonCompletedEvent(UUID userId, UUID lessonId) {}

    PagedResponse<CourseSummary> listPublishedCourses(UUID userId, CourseDifficulty difficulty, Pageable pageable);

    CourseDetailResponse getPublishedCourseBySlug(UUID userId, String slug);

    LessonDetailResponse getPublishedLessonBySlug(UUID userId, String slug);

    LessonCompletionResponse completeLesson(UUID userId, UUID lessonId);

    // Instructor & cross-module facades
    PagedResponse<CourseSummary> listAllCoursesForInstructor(Pageable pageable);

    CourseSummary createCourse(UUID actorId, UpsertCourseRequest request);

    CourseSummary updateCourse(UUID id, UpsertCourseRequest request);

    CourseSummary setCoursePublishStatus(UUID id, PublishStatus status);

    TopicWithLessons createTopic(UpsertTopicRequest request);

    TopicWithLessons updateTopic(UUID id, UpsertTopicRequest request);

    LessonDetailResponse createLesson(UUID actorId, UpsertLessonRequest request);

    LessonDetailResponse updateLesson(UUID id, UpsertLessonRequest request);

    LessonDetailResponse setLessonPublishStatus(UUID id, PublishStatus status);

    Optional<TopicSnapshot> findTopicBySlug(String slug);

    boolean topicExists(UUID topicId);

    Optional<LessonDetailResponse> findLessonById(UUID lessonId);

    Optional<LessonDetailResponse> findPublishedLessonById(UUID lessonId);

    List<TopicSnapshot> listPublishedTopicsWithLessons();

    Set<UUID> findCompletedLessonIdsByUser(UUID userId);

    long countPublishedCourses();

    long countPublishedLessons();

    long countDistinctRagSlugs();

    long countCompletedLessons(UUID userId);

    long countTotalCompletionsAcrossUsers();

    List<RecentLessonCompletion> findRecentCompletions(UUID userId);

    List<RagChunkDto> searchRagContext(UUID lessonId, String algorithmSlug, String query, int limit);

    // Seed helpers
    CourseSummary upsertSeedCourse(UpsertCourseRequest request, PublishStatus status);

    TopicWithLessons upsertSeedTopic(UpsertTopicRequest request);

    LessonDetailResponse upsertSeedLesson(UpsertLessonRequest request, PublishStatus status);

    void upsertSeedRagDocument(UpsertRagDocumentRequest request);
}
