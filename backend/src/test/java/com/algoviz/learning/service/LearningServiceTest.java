package com.algoviz.learning.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.core.exception.ApiException;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseEntity;
import com.algoviz.learning.domain.LessonCompletionEntity;
import com.algoviz.learning.domain.LessonEntity;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.learning.domain.TopicEntity;
import com.algoviz.learning.repository.CourseRepository;
import com.algoviz.learning.repository.LessonCompletionRepository;
import com.algoviz.learning.repository.LessonRepository;
import com.algoviz.learning.repository.RagKnowledgeChunkRepository;
import com.algoviz.learning.repository.TopicRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class LearningServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private TopicRepository topicRepository;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private LessonCompletionRepository completionRepository;

    @Mock
    private RagKnowledgeChunkRepository ragChunkRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private LearningServiceImpl learningService;

    @BeforeEach
    void setUp() {
        learningService = new LearningServiceImpl(
                courseRepository,
                topicRepository,
                lessonRepository,
                completionRepository,
                ragChunkRepository,
                redisTemplate,
                eventPublisher);
    }

    @Test
    void draftLessonIsInvisibleToStudents() {
        when(lessonRepository.findBySlugAndStatus("draft-lesson", PublishStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> learningService.getPublishedLessonBySlug(UUID.randomUUID(), "draft-lesson"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void completeLessonIsIdempotent() {
        UUID userId = UUID.randomUUID();
        UUID lessonId = UUID.randomUUID();
        LessonEntity lesson = new LessonEntity();
        lesson.setSlug("bubble-sort-intro");
        lesson.setTitle("Bubble Sort");
        lesson.setStatus(PublishStatus.PUBLISHED);
        Instant initialTime = Instant.parse("2026-12-01T10:00:00Z");

        LessonCompletionEntity existing = new LessonCompletionEntity();
        existing.setUserId(userId);
        existing.setLessonId(lessonId);
        existing.setCompletedAt(initialTime);

        when(lessonRepository.findByIdAndStatus(lessonId, PublishStatus.PUBLISHED))
                .thenReturn(Optional.of(lesson));
        when(completionRepository.findByUserIdAndLessonId(userId, lesson.getId()))
                .thenReturn(Optional.of(existing));

        LearningModuleService.LessonCompletionResponse response = learningService.completeLesson(userId, lessonId);

        assertThat(response.completed()).isTrue();
        assertThat(response.completedAt()).isEqualTo(initialTime);
        verify(completionRepository, never()).save(any());
    }

    @Test
    void setLessonPublishStatusEvictsParentCourseCacheKey() {
        UUID courseId = UUID.randomUUID();
        UUID topicId = UUID.randomUUID();
        UUID lessonId = UUID.randomUUID();

        CourseEntity course = new CourseEntity();
        course.setSlug("java-dsa-foundations");
        TopicEntity topic = new TopicEntity();
        topic.setCourseId(courseId);
        LessonEntity lesson = new LessonEntity();
        lesson.setTopicId(topicId);
        lesson.setSlug("bubble-sort-essentials");
        lesson.setTitle("Bubble Sort");
        lesson.setContentMarkdown("content");
        lesson.setReferenceJavaCode("class Main {}");
        lesson.setStatus(PublishStatus.DRAFT);

        when(lessonRepository.findById(lessonId)).thenReturn(Optional.of(lesson));
        when(lessonRepository.save(lesson)).thenReturn(lesson);
        when(topicRepository.findById(topicId)).thenReturn(Optional.of(topic));
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        learningService.setLessonPublishStatus(lessonId, PublishStatus.PUBLISHED);

        verify(redisTemplate).delete("lms:course:java-dsa-foundations");
    }

    @Test
    void findPublishedLessonByIdExcludesDraftLessonsAndChecksTopicExists() {
        UUID draftId = UUID.randomUUID();
        UUID topicId = UUID.randomUUID();
        when(lessonRepository.findByIdAndStatus(draftId, PublishStatus.PUBLISHED)).thenReturn(Optional.empty());
        when(topicRepository.existsById(topicId)).thenReturn(true);

        assertThat(learningService.findPublishedLessonById(draftId)).isEmpty();
        assertThat(learningService.topicExists(topicId)).isTrue();
    }

    @Test
    void draftLessonDoesNotIndexRagChunksUntilPublishedAndUnpublishDeletesThem() {
        UUID actorId = UUID.randomUUID();
        UUID topicId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID lessonId = UUID.randomUUID();

        TopicEntity topic = new TopicEntity();
        topic.setCourseId(courseId);
        CourseEntity course = new CourseEntity();
        course.setSlug("java-dsa-foundations");

        when(topicRepository.existsById(topicId)).thenReturn(true);
        when(lessonRepository.existsBySlug("quick-sort-guide")).thenReturn(false);
        when(lessonRepository.save(any(LessonEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(topicRepository.findById(topicId)).thenReturn(Optional.of(topic));
        when(courseRepository.findById(courseId)).thenReturn(Optional.of(course));

        learningService.createLesson(
                actorId,
                new LearningModuleService.UpsertLessonRequest(
                        topicId,
                        "quick-sort-guide",
                        "Quick Sort Guide",
                        "Paragraph 1 about pivot.\n\nParagraph 2 about Lomuto partitioning.",
                        "O(n log n)",
                        "O(log n)",
                        "class Main {}",
                        "quick-sort",
                        3));

        verify(ragChunkRepository, never()).saveAll(any());

        LessonEntity draftEntity = new LessonEntity();
        draftEntity.setTopicId(topicId);
        draftEntity.setSlug("quick-sort-guide");
        draftEntity.setTitle("Quick Sort Guide");
        draftEntity.setContentMarkdown("Paragraph 1.\n\nParagraph 2.");
        draftEntity.setReferenceJavaCode("class Main {}");
        draftEntity.setLinkedAlgorithmSlug("quick-sort");
        draftEntity.setStatus(PublishStatus.DRAFT);
        when(lessonRepository.findById(lessonId)).thenReturn(Optional.of(draftEntity));

        learningService.setLessonPublishStatus(lessonId, PublishStatus.PUBLISHED);
        verify(ragChunkRepository).saveAll(any());

        learningService.setLessonPublishStatus(lessonId, PublishStatus.DRAFT);
        verify(ragChunkRepository, org.mockito.Mockito.atLeastOnce()).deleteByLessonId(draftEntity.getId());
    }

    @Test
    void upsertSeedRagDocumentSplitsParagraphsAndSearchPrioritizesLessonThenAlgorithmThenFts() {
        com.algoviz.learning.domain.RagKnowledgeChunkEntity lessonChunk =
                new com.algoviz.learning.domain.RagKnowledgeChunkEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(lessonChunk, "id", UUID.randomUUID());
        lessonChunk.setTitle("Lesson Chunk");
        lessonChunk.setAlgorithmSlug("bfs");
        lessonChunk.setContentMarkdown("Lesson detail");

        com.algoviz.learning.domain.RagKnowledgeChunkEntity algoChunk =
                new com.algoviz.learning.domain.RagKnowledgeChunkEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(algoChunk, "id", UUID.randomUUID());
        algoChunk.setTitle("BFS Reference");
        algoChunk.setAlgorithmSlug("bfs");
        algoChunk.setContentMarkdown("Enqueue marked visited");

        com.algoviz.learning.domain.RagKnowledgeChunkEntity ftsChunk =
                new com.algoviz.learning.domain.RagKnowledgeChunkEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(ftsChunk, "id", UUID.randomUUID());
        ftsChunk.setTitle("Queue Basics");
        ftsChunk.setAlgorithmSlug("queue");
        ftsChunk.setContentMarkdown("FIFO ArrayDeque");

        UUID lessonId = UUID.randomUUID();
        when(ragChunkRepository.findByLessonIdOrderByChunkIndexAsc(lessonId)).thenReturn(List.of(lessonChunk));
        when(ragChunkRepository.findByAlgorithmSlugOrderByChunkIndexAsc("bfs")).thenReturn(List.of(algoChunk));
        when(ragChunkRepository.searchFullText("bfs queue", 3)).thenReturn(List.of(ftsChunk));

        List<LearningModuleService.RagChunkDto> result =
                learningService.searchRagContext(lessonId, "bfs", "bfs   queue", 3);

        assertThat(result).extracting(LearningModuleService.RagChunkDto::title)
                .containsExactly("Lesson Chunk", "BFS Reference", "Queue Basics");

        String longPara1 = "A".repeat(600);
        String longPara2 = "B".repeat(600);
        learningService.upsertSeedRagDocument(new LearningModuleService.UpsertRagDocumentRequest(
                "dijkstra", "Dijkstra Shortest Path", longPara1 + "\n\n" + longPara2));

        verify(ragChunkRepository).deleteByLessonIdIsNullAndAlgorithmSlug("dijkstra");
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<com.algoviz.learning.domain.RagKnowledgeChunkEntity>> savedCaptor =
                org.mockito.ArgumentCaptor.forClass(List.class);
        verify(ragChunkRepository).saveAll(savedCaptor.capture());
        assertThat(savedCaptor.getValue()).hasSize(2);
        assertThat(savedCaptor.getValue().get(0).getContentMarkdown()).isEqualTo(longPara1);
        assertThat(savedCaptor.getValue().get(1).getContentMarkdown()).isEqualTo(longPara2);
    }

    @Test
    void searchRagContextResolvesCanonicalAlgorithmSlugAliasesForHeapAndAvl() {
        com.algoviz.learning.domain.RagKnowledgeChunkEntity heapChunk =
                new com.algoviz.learning.domain.RagKnowledgeChunkEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(heapChunk, "id", UUID.randomUUID());
        heapChunk.setTitle("Binary Heap (Min-Heap / Max-Heap)");
        heapChunk.setAlgorithmSlug("heap");
        heapChunk.setContentMarkdown("Sift-up and sift-down run in O(log n).");

        com.algoviz.learning.domain.RagKnowledgeChunkEntity avlChunk =
                new com.algoviz.learning.domain.RagKnowledgeChunkEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(avlChunk, "id", UUID.randomUUID());
        avlChunk.setTitle("AVL Self-Balancing Binary Search Tree");
        avlChunk.setAlgorithmSlug("avl-tree");
        avlChunk.setContentMarkdown("Balances heights via LL, RR, LR, RL rotations.");

        when(ragChunkRepository.findByAlgorithmSlugOrderByChunkIndexAsc("binary-heap"))
                .thenReturn(List.of());
        when(ragChunkRepository.findByAlgorithmSlugOrderByChunkIndexAsc("heap"))
                .thenReturn(List.of(heapChunk));
        when(ragChunkRepository.findByAlgorithmSlugOrderByChunkIndexAsc("avl"))
                .thenReturn(List.of());
        when(ragChunkRepository.findByAlgorithmSlugOrderByChunkIndexAsc("avl-tree"))
                .thenReturn(List.of(avlChunk));

        List<LearningModuleService.RagChunkDto> heapResults =
                learningService.searchRagContext(null, "binary-heap", "explain heap", 3);
        List<LearningModuleService.RagChunkDto> avlResults =
                learningService.searchRagContext(null, "avl", "explain rotations", 3);

        assertThat(heapResults).extracting(LearningModuleService.RagChunkDto::algorithmSlug).containsExactly("heap");
        assertThat(avlResults).extracting(LearningModuleService.RagChunkDto::algorithmSlug).containsExactly("avl-tree");
    }

    @Test
    void listPublishedCoursesWithNullUserSkipsCompletionQueryAndCountsDelegateCleanly() {
        CourseEntity course = new CourseEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(course, "id", UUID.randomUUID());
        course.setSlug("java-dsa-foundations");
        course.setTitle("Java DSA Foundations");
        course.setDescription("Core Java DSA");
        course.setDifficulty(com.algoviz.learning.domain.CourseDifficulty.BEGINNER);
        course.setSortOrder(1);
        course.setStatus(PublishStatus.PUBLISHED);

        when(courseRepository.findByStatus(eq(PublishStatus.PUBLISHED), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(course)));
        when(topicRepository.findByCourseIdAndStatusOrderBySortOrderAsc(course.getId(), PublishStatus.PUBLISHED))
                .thenReturn(List.of());
        when(courseRepository.countByStatus(PublishStatus.PUBLISHED)).thenReturn(3L);
        when(ragChunkRepository.countDistinctAlgorithmSlugs()).thenReturn(212L);

        var page = learningService.listPublishedCourses(
                null, null, org.springframework.data.domain.PageRequest.of(0, 20));

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).completedLessonCount()).isZero();
        verify(completionRepository, never()).findByUserId(any());
        assertThat(learningService.countPublishedCourses()).isEqualTo(3L);
        assertThat(learningService.countDistinctRagSlugs()).isEqualTo(212L);
    }
}
