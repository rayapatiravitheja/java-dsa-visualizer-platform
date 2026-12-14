package com.algoviz.learning.service;

import com.algoviz.core.exception.ApiException;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.CourseEntity;
import com.algoviz.learning.domain.LessonCompletionEntity;
import com.algoviz.learning.domain.LessonEntity;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.learning.domain.RagKnowledgeChunkEntity;
import com.algoviz.learning.domain.TopicEntity;
import com.algoviz.learning.repository.CourseRepository;
import com.algoviz.learning.repository.LessonCompletionRepository;
import com.algoviz.learning.repository.LessonRepository;
import com.algoviz.learning.repository.RagKnowledgeChunkRepository;
import com.algoviz.learning.repository.TopicRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LearningServiceImpl implements LearningModuleService {

    private static final int MAX_CHUNK_CHARS = 900;
    private static final Map<String, List<String>> RAG_SLUG_ALIASES = Map.of(
            "binary-heap", List.of("binary-heap", "heap"),
            "heap", List.of("heap", "binary-heap"),
            "avl", List.of("avl", "avl-tree"),
            "avl-tree", List.of("avl-tree", "avl"));

    private final CourseRepository courseRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final LessonCompletionRepository completionRepository;
    private final RagKnowledgeChunkRepository ragChunkRepository;
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher eventPublisher;

    public LearningServiceImpl(
            CourseRepository courseRepository,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            LessonCompletionRepository completionRepository,
            RagKnowledgeChunkRepository ragChunkRepository,
            StringRedisTemplate redisTemplate,
            ApplicationEventPublisher eventPublisher) {
        this.courseRepository = courseRepository;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.completionRepository = completionRepository;
        this.ragChunkRepository = ragChunkRepository;
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public PagedResponse<CourseSummary> listPublishedCourses(
            UUID userId, CourseDifficulty difficulty, Pageable pageable) {
        Set<UUID> completedIds = findCompletedLessonIdsByUser(userId);
        Page<CourseEntity> courses = difficulty == null
                ? courseRepository.findByStatus(PublishStatus.PUBLISHED, pageable)
                : courseRepository.findByStatusAndDifficulty(PublishStatus.PUBLISHED, difficulty, pageable);
        return PagedResponse.from(courses.map(c -> toCourseSummary(c, PublishStatus.PUBLISHED, completedIds)));
    }

    @Override
    public CourseDetailResponse getPublishedCourseBySlug(UUID userId, String slug) {
        CourseEntity course = courseRepository
                .findBySlugAndStatus(slug, PublishStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("COURSE_NOT_FOUND", "Course not found"));
        Set<UUID> completedIds = findCompletedLessonIdsByUser(userId);
        List<TopicEntity> topics =
                topicRepository.findByCourseIdAndStatusOrderBySortOrderAsc(course.getId(), PublishStatus.PUBLISHED);
        List<UUID> topicIds = topics.stream().map(TopicEntity::getId).toList();
        Map<UUID, List<LessonEntity>> lessonsByTopic = topicIds.isEmpty()
                ? Map.of()
                : lessonRepository
                        .findByTopicIdInAndStatusOrderBySortOrderAsc(topicIds, PublishStatus.PUBLISHED)
                        .stream()
                        .collect(Collectors.groupingBy(LessonEntity::getTopicId));

        List<TopicWithLessons> topicDtos = topics.stream()
                .map(t -> {
                    List<LessonSummary> lessonSummaries = lessonsByTopic
                            .getOrDefault(t.getId(), List.of())
                            .stream()
                            .map(l -> new LessonSummary(
                                    l.getId(),
                                    l.getSlug(),
                                    l.getTitle(),
                                    l.getSortOrder(),
                                    l.getLinkedAlgorithmSlug(),
                                    completedIds.contains(l.getId())))
                            .toList();
                    return new TopicWithLessons(
                            t.getId(), t.getSlug(), t.getTitle(), t.getDescription(), t.getSortOrder(), lessonSummaries);
                })
                .toList();
        return new CourseDetailResponse(toCourseSummary(course, PublishStatus.PUBLISHED, completedIds), topicDtos);
    }

    @Override
    public LessonDetailResponse getPublishedLessonBySlug(UUID userId, String slug) {
        LessonEntity lesson = lessonRepository
                .findBySlugAndStatus(slug, PublishStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("LESSON_NOT_FOUND", "Lesson not found"));
        boolean completed =
                completionRepository.findByUserIdAndLessonId(userId, lesson.getId()).isPresent();
        return toLessonDetail(lesson, completed);
    }

    @Override
    @Transactional
    public LessonCompletionResponse completeLesson(UUID userId, UUID lessonId) {
        LessonEntity lesson = lessonRepository
                .findByIdAndStatus(lessonId, PublishStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("LESSON_NOT_FOUND", "Lesson not found"));
        Optional<LessonCompletionEntity> existing = completionRepository.findByUserIdAndLessonId(userId, lesson.getId());
        if (existing.isPresent()) {
            return new LessonCompletionResponse(
                    lesson.getId(), true, existing.get().getCompletedAt());
        }
        LessonCompletionEntity completion = new LessonCompletionEntity();
        completion.setUserId(userId);
        completion.setLessonId(lesson.getId());
        LessonCompletionEntity saved = completionRepository.save(completion);
        eventPublisher.publishEvent(new LessonCompletedEvent(userId, lesson.getId()));
        return new LessonCompletionResponse(lesson.getId(), true, saved.getCompletedAt());
    }

    @Override
    public PagedResponse<CourseSummary> listAllCoursesForInstructor(Pageable pageable) {
        return PagedResponse.from(
                courseRepository.findAll(pageable).map(c -> toCourseSummary(c, null, Set.of())));
    }

    @Override
    @Transactional
    public CourseSummary createCourse(UUID actorId, UpsertCourseRequest request) {
        if (courseRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("COURSE_SLUG_EXISTS", "Course slug already exists");
        }
        CourseEntity entity = new CourseEntity();
        applyCourseFields(entity, request);
        entity.setStatus(PublishStatus.DRAFT);
        entity.setCreatedBy(actorId);
        CourseEntity saved = courseRepository.save(entity);
        evictCourseCaches(saved.getSlug());
        return toCourseSummary(saved, null, Set.of());
    }

    @Override
    @Transactional
    public CourseSummary updateCourse(UUID id, UpsertCourseRequest request) {
        CourseEntity entity = courseRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("COURSE_NOT_FOUND", "Course not found"));
        if (!entity.getSlug().equals(request.slug()) && courseRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("COURSE_SLUG_EXISTS", "Course slug already exists");
        }
        String oldSlug = entity.getSlug();
        applyCourseFields(entity, request);
        CourseEntity saved = courseRepository.save(entity);
        evictCourseCaches(oldSlug);
        evictCourseCaches(saved.getSlug());
        return toCourseSummary(saved, null, Set.of());
    }

    @Override
    @Transactional
    public CourseSummary setCoursePublishStatus(UUID id, PublishStatus status) {
        CourseEntity entity = courseRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("COURSE_NOT_FOUND", "Course not found"));
        entity.setStatus(status);
        CourseEntity saved = courseRepository.save(entity);
        evictCourseCaches(saved.getSlug());
        return toCourseSummary(saved, null, Set.of());
    }

    @Override
    @Transactional
    public TopicWithLessons createTopic(UpsertTopicRequest request) {
        CourseEntity course = courseRepository
                .findById(request.courseId())
                .orElseThrow(() -> ApiException.notFound("COURSE_NOT_FOUND", "Course not found"));
        if (topicRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("TOPIC_SLUG_EXISTS", "Topic slug already exists");
        }
        TopicEntity topic = new TopicEntity();
        topic.setCourseId(course.getId());
        topic.setSlug(request.slug());
        topic.setTitle(request.title().trim());
        topic.setDescription(request.description().trim());
        topic.setSortOrder(request.sortOrder());
        topic.setStatus(request.status() != null ? request.status() : PublishStatus.DRAFT);
        TopicEntity saved = topicRepository.save(topic);
        evictCourseCaches(course.getSlug());
        return new TopicWithLessons(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getDescription(), saved.getSortOrder(), List.of());
    }

    @Override
    @Transactional
    public TopicWithLessons updateTopic(UUID id, UpsertTopicRequest request) {
        TopicEntity topic = topicRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("TOPIC_NOT_FOUND", "Topic not found"));
        CourseEntity course = courseRepository
                .findById(request.courseId())
                .orElseThrow(() -> ApiException.notFound("COURSE_NOT_FOUND", "Course not found"));
        if (!topic.getSlug().equals(request.slug()) && topicRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("TOPIC_SLUG_EXISTS", "Topic slug already exists");
        }
        topic.setCourseId(course.getId());
        topic.setSlug(request.slug());
        topic.setTitle(request.title().trim());
        topic.setDescription(request.description().trim());
        topic.setSortOrder(request.sortOrder());
        if (request.status() != null) {
            topic.setStatus(request.status());
        }
        TopicEntity saved = topicRepository.save(topic);
        evictCourseCaches(course.getSlug());
        return new TopicWithLessons(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getDescription(), saved.getSortOrder(), List.of());
    }

    @Override
    @Transactional
    public LessonDetailResponse createLesson(UUID actorId, UpsertLessonRequest request) {
        if (!topicRepository.existsById(request.topicId())) {
            throw ApiException.notFound("TOPIC_NOT_FOUND", "Topic not found");
        }
        if (lessonRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("LESSON_SLUG_EXISTS", "Lesson slug already exists");
        }
        LessonEntity lesson = new LessonEntity();
        applyLessonFields(lesson, request);
        lesson.setStatus(PublishStatus.DRAFT);
        lesson.setCreatedBy(actorId);
        LessonEntity saved = lessonRepository.save(lesson);
        evictCourseCachesByTopicId(saved.getTopicId());
        return toLessonDetail(saved, false);
    }

    @Override
    @Transactional
    public LessonDetailResponse updateLesson(UUID id, UpsertLessonRequest request) {
        LessonEntity lesson = lessonRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("LESSON_NOT_FOUND", "Lesson not found"));
        if (!topicRepository.existsById(request.topicId())) {
            throw ApiException.notFound("TOPIC_NOT_FOUND", "Topic not found");
        }
        if (!lesson.getSlug().equals(request.slug()) && lessonRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("LESSON_SLUG_EXISTS", "Lesson slug already exists");
        }
        applyLessonFields(lesson, request);
        LessonEntity saved = lessonRepository.save(lesson);
        if (saved.getStatus() == PublishStatus.PUBLISHED) {
            indexRagChunks(saved);
        } else {
            ragChunkRepository.deleteByLessonId(saved.getId());
        }
        evictCourseCachesByTopicId(saved.getTopicId());
        return toLessonDetail(saved, false);
    }

    @Override
    @Transactional
    public LessonDetailResponse setLessonPublishStatus(UUID id, PublishStatus status) {
        LessonEntity lesson = lessonRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("LESSON_NOT_FOUND", "Lesson not found"));
        lesson.setStatus(status);
        LessonEntity saved = lessonRepository.save(lesson);
        if (status == PublishStatus.PUBLISHED) {
            indexRagChunks(saved);
        } else {
            ragChunkRepository.deleteByLessonId(saved.getId());
        }
        evictCourseCachesByTopicId(saved.getTopicId());
        return toLessonDetail(saved, false);
    }

    @Override
    public Optional<TopicSnapshot> findTopicBySlug(String slug) {
        return topicRepository.findBySlug(slug).map(this::toTopicSnapshot);
    }

    @Override
    public boolean topicExists(UUID topicId) {
        return topicRepository.existsById(topicId);
    }

    @Override
    public Optional<LessonDetailResponse> findLessonById(UUID lessonId) {
        return lessonRepository.findById(lessonId).map(l -> toLessonDetail(l, false));
    }

    @Override
    public Optional<LessonDetailResponse> findPublishedLessonById(UUID lessonId) {
        return lessonRepository
                .findByIdAndStatus(lessonId, PublishStatus.PUBLISHED)
                .map(l -> toLessonDetail(l, false));
    }

    @Override
    public List<TopicSnapshot> listPublishedTopicsWithLessons() {
        return topicRepository.findByStatusOrderBySortOrderAsc(PublishStatus.PUBLISHED).stream()
                .map(this::toTopicSnapshot)
                .toList();
    }

    @Override
    public Set<UUID> findCompletedLessonIdsByUser(UUID userId) {
        if (userId == null) {
            return Set.of();
        }
        return completionRepository.findByUserId(userId).stream()
                .map(LessonCompletionEntity::getLessonId)
                .collect(Collectors.toSet());
    }

    @Override
    public long countPublishedCourses() {
        return courseRepository.countByStatus(PublishStatus.PUBLISHED);
    }

    @Override
    public long countPublishedLessons() {
        return lessonRepository.countByStatus(PublishStatus.PUBLISHED);
    }

    @Override
    public long countDistinctRagSlugs() {
        return ragChunkRepository.countDistinctAlgorithmSlugs();
    }

    @Override
    public long countCompletedLessons(UUID userId) {
        return completionRepository.countByUserId(userId);
    }

    @Override
    public long countTotalCompletionsAcrossUsers() {
        return completionRepository.count();
    }

    @Override
    public List<RecentLessonCompletion> findRecentCompletions(UUID userId) {
        List<LessonCompletionEntity> completions = completionRepository.findTop10ByUserIdOrderByCompletedAtDesc(userId);
        if (completions.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> titles = lessonRepository
                .findAllById(completions.stream().map(LessonCompletionEntity::getLessonId).toList())
                .stream()
                .collect(Collectors.toMap(LessonEntity::getId, LessonEntity::getTitle));
        return completions.stream()
                .map(c -> new RecentLessonCompletion(
                        titles.getOrDefault(c.getLessonId(), "Lesson"), c.getCompletedAt()))
                .toList();
    }

    @Override
    public List<RagChunkDto> searchRagContext(UUID lessonId, String algorithmSlug, String query, int limit) {
        int boundedLimit = Math.max(1, Math.min(limit, 8));
        Map<UUID, RagKnowledgeChunkEntity> combined = new LinkedHashMap<>();
        if (lessonId != null) {
            ragChunkRepository
                    .findByLessonIdOrderByChunkIndexAsc(lessonId)
                    .forEach(c -> combined.put(c.getId(), c));
        }
        if (algorithmSlug != null && !algorithmSlug.isBlank()) {
            String normalizedSlug = algorithmSlug.trim();
            for (String candidate : RAG_SLUG_ALIASES.getOrDefault(normalizedSlug, List.of(normalizedSlug))) {
                ragChunkRepository
                        .findByAlgorithmSlugOrderByChunkIndexAsc(candidate)
                        .forEach(c -> combined.putIfAbsent(c.getId(), c));
            }
        }
        if (query != null && !query.isBlank() && combined.size() < boundedLimit) {
            String trimmedQuery = query.trim().replaceAll("\\s+", " ");
            if (trimmedQuery.length() > 300) {
                trimmedQuery = trimmedQuery.substring(0, 300);
            }
            ragChunkRepository
                    .searchFullText(trimmedQuery, boundedLimit)
                    .forEach(c -> combined.putIfAbsent(c.getId(), c));
        }
        return combined.values().stream()
                .limit(boundedLimit)
                .map(c -> new RagChunkDto(
                        c.getId(), c.getLessonId(), c.getAlgorithmSlug(), c.getTitle(), c.getContentMarkdown()))
                .toList();
    }

    @Override
    @Transactional
    public CourseSummary upsertSeedCourse(UpsertCourseRequest request, PublishStatus status) {
        CourseEntity entity = courseRepository.findBySlug(request.slug()).orElseGet(CourseEntity::new);
        applyCourseFields(entity, request);
        entity.setStatus(status);
        return toCourseSummary(courseRepository.save(entity), null, Set.of());
    }

    @Override
    @Transactional
    public TopicWithLessons upsertSeedTopic(UpsertTopicRequest request) {
        TopicEntity entity = topicRepository.findBySlug(request.slug()).orElseGet(TopicEntity::new);
        entity.setCourseId(request.courseId());
        entity.setSlug(request.slug());
        entity.setTitle(request.title().trim());
        entity.setDescription(request.description().trim());
        entity.setSortOrder(request.sortOrder());
        entity.setStatus(request.status() != null ? request.status() : PublishStatus.PUBLISHED);
        TopicEntity saved = topicRepository.save(entity);
        return new TopicWithLessons(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getDescription(), saved.getSortOrder(), List.of());
    }

    @Override
    @Transactional
    public LessonDetailResponse upsertSeedLesson(UpsertLessonRequest request, PublishStatus status) {
        LessonEntity entity = lessonRepository.findBySlug(request.slug()).orElseGet(LessonEntity::new);
        applyLessonFields(entity, request);
        entity.setStatus(status);
        LessonEntity saved = lessonRepository.save(entity);
        if (status == PublishStatus.PUBLISHED) {
            indexRagChunks(saved);
        } else {
            ragChunkRepository.deleteByLessonId(saved.getId());
        }
        return toLessonDetail(saved, false);
    }

    @Override
    @Transactional
    public void upsertSeedRagDocument(UpsertRagDocumentRequest request) {
        ragChunkRepository.deleteByLessonIdIsNullAndAlgorithmSlug(request.algorithmSlug());
        ragChunkRepository.flush();
        List<String> parts = splitMarkdownChunks(request.contentMarkdown(), MAX_CHUNK_CHARS);
        List<RagKnowledgeChunkEntity> chunks = new ArrayList<>();
        int idx = 0;
        for (String part : parts) {
            RagKnowledgeChunkEntity chunk = new RagKnowledgeChunkEntity();
            chunk.setLessonId(null);
            chunk.setAlgorithmSlug(request.algorithmSlug());
            chunk.setTitle(request.title().trim());
            chunk.setChunkIndex(idx++);
            chunk.setContentMarkdown(part);
            chunk.setMetadataJson("{\"source\":\"curriculum-rag\",\"algorithmSlug\":\""
                    + request.algorithmSlug()
                    + "\"}");
            chunks.add(chunk);
        }
        if (!chunks.isEmpty()) {
            ragChunkRepository.saveAll(chunks);
        }
    }

    private TopicSnapshot toTopicSnapshot(TopicEntity topic) {
        List<UUID> lessonIds = lessonRepository
                .findByTopicIdAndStatusOrderBySortOrderAsc(topic.getId(), PublishStatus.PUBLISHED)
                .stream()
                .map(LessonEntity::getId)
                .toList();
        return new TopicSnapshot(topic.getId(), topic.getSlug(), topic.getTitle(), lessonIds);
    }

    private CourseSummary toCourseSummary(CourseEntity course, PublishStatus filterStatus, Set<UUID> completedIds) {
        List<TopicEntity> topics = filterStatus == null
                ? topicRepository.findByCourseIdOrderBySortOrderAsc(course.getId())
                : topicRepository.findByCourseIdAndStatusOrderBySortOrderAsc(course.getId(), filterStatus);
        List<UUID> topicIds = topics.stream().map(TopicEntity::getId).toList();
        List<LessonEntity> lessons = topicIds.isEmpty()
                ? List.of()
                : (filterStatus == null
                        ? lessonRepository.findByTopicIdInOrderBySortOrderAsc(topicIds)
                        : lessonRepository.findByTopicIdInAndStatusOrderBySortOrderAsc(topicIds, filterStatus));
        int completedCount = (int) lessons.stream().filter(l -> completedIds.contains(l.getId())).count();
        return new CourseSummary(
                course.getId(),
                course.getSlug(),
                course.getTitle(),
                course.getDescription(),
                course.getDifficulty(),
                course.getSortOrder(),
                course.getStatus(),
                topics.size(),
                lessons.size(),
                completedCount);
    }

    private LessonDetailResponse toLessonDetail(LessonEntity lesson, boolean completed) {
        return new LessonDetailResponse(
                lesson.getId(),
                lesson.getTopicId(),
                lesson.getSlug(),
                lesson.getTitle(),
                lesson.getContentMarkdown(),
                lesson.getTimeComplexity(),
                lesson.getSpaceComplexity(),
                lesson.getReferenceJavaCode(),
                lesson.getLinkedAlgorithmSlug(),
                lesson.getStatus(),
                completed);
    }

    private void applyCourseFields(CourseEntity entity, UpsertCourseRequest request) {
        entity.setSlug(request.slug());
        entity.setTitle(request.title().trim());
        entity.setDescription(request.description().trim());
        entity.setDifficulty(request.difficulty());
        entity.setSortOrder(request.sortOrder());
    }

    private void applyLessonFields(LessonEntity entity, UpsertLessonRequest request) {
        entity.setTopicId(request.topicId());
        entity.setSlug(request.slug());
        entity.setTitle(request.title().trim());
        entity.setContentMarkdown(request.contentMarkdown());
        entity.setTimeComplexity(request.timeComplexity());
        entity.setSpaceComplexity(request.spaceComplexity());
        entity.setReferenceJavaCode(request.referenceJavaCode());
        entity.setLinkedAlgorithmSlug(request.linkedAlgorithmSlug());
        entity.setSortOrder(request.sortOrder());
    }

    private void indexRagChunks(LessonEntity lesson) {
        ragChunkRepository.deleteByLessonId(lesson.getId());
        ragChunkRepository.flush();
        List<String> parts = splitMarkdownChunks(lesson.getContentMarkdown(), MAX_CHUNK_CHARS);
        List<RagKnowledgeChunkEntity> chunks = new ArrayList<>();
        int idx = 0;
        for (String part : parts) {
            RagKnowledgeChunkEntity chunk = new RagKnowledgeChunkEntity();
            chunk.setLessonId(lesson.getId());
            chunk.setAlgorithmSlug(lesson.getLinkedAlgorithmSlug());
            chunk.setTitle(lesson.getTitle());
            chunk.setChunkIndex(idx++);
            chunk.setContentMarkdown(part);
            chunk.setMetadataJson("{\"lessonSlug\":\"" + lesson.getSlug() + "\"}");
            chunks.add(chunk);
        }
        if (!chunks.isEmpty()) {
            ragChunkRepository.saveAll(chunks);
        }
    }

    private List<String> splitMarkdownChunks(String content, int maxChars) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        List<String> chunks = new ArrayList<>();
        String[] paragraphs = content.trim().split("\\R{2,}");
        StringBuilder current = new StringBuilder();
        for (String rawParagraph : paragraphs) {
            String paragraph = rawParagraph.trim();
            if (paragraph.isEmpty()) {
                continue;
            }
            if (paragraph.length() > maxChars) {
                if (!current.isEmpty()) {
                    chunks.add(current.toString());
                    current.setLength(0);
                }
                for (int start = 0; start < paragraph.length(); start += maxChars) {
                    int end = Math.min(paragraph.length(), start + maxChars);
                    chunks.add(paragraph.substring(start, end));
                }
                continue;
            }
            if (!current.isEmpty() && current.length() + 2 + paragraph.length() > maxChars) {
                chunks.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append("\n\n");
            }
            current.append(paragraph);
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    private void evictCourseCachesByTopicId(UUID topicId) {
        if (topicId == null) {
            return;
        }
        topicRepository
                .findById(topicId)
                .flatMap(t -> courseRepository.findById(t.getCourseId()))
                .ifPresent(c -> evictCourseCaches(c.getSlug()));
    }

    private void evictCourseCaches(String slug) {
        try {
            redisTemplate.delete("lms:course:" + slug);
        } catch (RuntimeException ignored) {
            // Cache eviction failures must not fail authoring mutations
        }
    }
}
