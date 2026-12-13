package com.algoviz.learning.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.service.AlgorithmCatalogLoader;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

class CurriculumSeedRunnerTest {

    private static final Set<String> SUPPORTED_HARNESS_TYPES = Set.of(
            "int", "long", "double", "boolean", "String", "int[]", "long[]", "String[]", "List<Integer>", "List<String>");
    private static final Pattern SIGNATURE_PATTERN = Pattern.compile(
            "^\\s*(?:public\\s+)?(?:static\\s+)?([A-Za-z0-9_<>,\\s\\[\\]]+?)\\s+[A-Za-z_][A-Za-z0-9_]*\\s*\\((.*)\\)\\s*;?\\s*$");

    @Test
    void seedsAllThreeCoursesFourteenCategoriesAndFullCatalogRagCoverage() {
        AlgorithmModuleService algorithmService = mock(AlgorithmModuleService.class);
        LearningModuleService learningService = mock(LearningModuleService.class);
        PracticeModuleService practiceService = mock(PracticeModuleService.class);

        UUID courseId = UUID.randomUUID();
        UUID topicId = UUID.randomUUID();
        when(learningService.upsertSeedCourse(any(), any()))
                .thenReturn(new LearningModuleService.CourseSummary(
                        courseId,
                        "java-dsa-foundations",
                        "Course",
                        "Desc",
                        CourseDifficulty.BEGINNER,
                        1,
                        PublishStatus.PUBLISHED,
                        0,
                        0,
                        0));
        when(learningService.upsertSeedTopic(any()))
                .thenReturn(new LearningModuleService.TopicWithLessons(
                        topicId, "topic", "Topic", "Desc", 1, List.of()));

        CurriculumSeedRunner runner = new CurriculumSeedRunner(
                algorithmService, learningService, practiceService, new PathMatchingResourcePatternResolver());

        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<LearningModuleService.UpsertCourseRequest> courseCaptor =
                ArgumentCaptor.forClass(LearningModuleService.UpsertCourseRequest.class);
        verify(learningService, atLeast(3)).upsertSeedCourse(courseCaptor.capture(), any());
        assertThat(courseCaptor.getAllValues())
                .extracting(LearningModuleService.UpsertCourseRequest::slug)
                .containsExactly(
                        "java-dsa-foundations",
                        "java-dsa-core-structures",
                        "java-dsa-algorithmic-paradigms");

        ArgumentCaptor<LearningModuleService.UpsertTopicRequest> topicCaptor =
                ArgumentCaptor.forClass(LearningModuleService.UpsertTopicRequest.class);
        verify(learningService, atLeast(6)).upsertSeedTopic(topicCaptor.capture());
        assertThat(topicCaptor.getAllValues().stream()
                        .map(LearningModuleService.UpsertTopicRequest::slug)
                        .distinct()
                        .count())
                .isEqualTo(topicCaptor.getAllValues().size());

        AlgorithmCatalogLoader catalogLoader = new AlgorithmCatalogLoader(new ObjectMapper());
        List<AlgorithmCatalogLoader.CatalogEntry> catalogEntries = catalogLoader.loadCatalog();
        Map<String, AlgorithmCategory> categoryBySlug = catalogEntries.stream()
                .collect(Collectors.toMap(
                        AlgorithmCatalogLoader.CatalogEntry::slug,
                        AlgorithmCatalogLoader.CatalogEntry::category));

        ArgumentCaptor<LearningModuleService.UpsertLessonRequest> lessonCaptor =
                ArgumentCaptor.forClass(LearningModuleService.UpsertLessonRequest.class);
        verify(learningService, atLeast(15)).upsertSeedLesson(lessonCaptor.capture(), any());
        Set<AlgorithmCategory> coveredCategories = EnumSet.noneOf(AlgorithmCategory.class);
        for (LearningModuleService.UpsertLessonRequest lesson : lessonCaptor.getAllValues()) {
            assertThat(categoryBySlug).containsKey(lesson.linkedAlgorithmSlug());
            coveredCategories.add(categoryBySlug.get(lesson.linkedAlgorithmSlug()));
        }
        assertThat(coveredCategories)
                .containsAll(List.of(
                        AlgorithmCategory.ARRAYS_TECHNIQUES,
                        AlgorithmCategory.SORTING,
                        AlgorithmCategory.STRINGS,
                        AlgorithmCategory.LINKED_LIST,
                        AlgorithmCategory.STACK_QUEUE,
                        AlgorithmCategory.TREE,
                        AlgorithmCategory.GRAPH,
                        AlgorithmCategory.DYNAMIC_PROGRAMMING,
                        AlgorithmCategory.GREEDY,
                        AlgorithmCategory.BACKTRACKING,
                        AlgorithmCategory.BIT_MANIPULATION,
                        AlgorithmCategory.MATHEMATICAL,
                        AlgorithmCategory.COMPUTATIONAL_GEOMETRY,
                        AlgorithmCategory.CONCURRENCY_ADVANCED));

        ArgumentCaptor<PracticeModuleService.UpsertChallengeRequest> challengeCaptor =
                ArgumentCaptor.forClass(PracticeModuleService.UpsertChallengeRequest.class);
        verify(practiceService, atLeast(8)).upsertSeedChallenge(challengeCaptor.capture(), any());
        assertThat(challengeCaptor.getAllValues())
                .allSatisfy(challenge -> {
                    assertThat(challenge.starterCode()).contains("class Solution");
                    assertThat(challenge.testCases().stream()
                                    .filter(tc -> !tc.isHidden())
                                    .count())
                            .isGreaterThanOrEqualTo(2);
                    assertThat(challenge.testCases().stream()
                                    .filter(PracticeModuleService.TestCaseInput::isHidden)
                                    .count())
                            .isGreaterThanOrEqualTo(1);
                    assertSupportedSignature(challenge.methodSignature());
                });
        assertThat(challengeCaptor.getAllValues().stream()
                        .map(PracticeModuleService.UpsertChallengeRequest::slug)
                        .distinct()
                        .count())
                .isEqualTo(challengeCaptor.getAllValues().size());

        ArgumentCaptor<PracticeModuleService.UpsertQuizRequest> quizCaptor =
                ArgumentCaptor.forClass(PracticeModuleService.UpsertQuizRequest.class);
        verify(practiceService, atLeast(7)).upsertSeedQuiz(quizCaptor.capture(), any());
        assertThat(quizCaptor.getAllValues().stream()
                        .map(PracticeModuleService.UpsertQuizRequest::slug)
                        .distinct()
                        .count())
                .isEqualTo(quizCaptor.getAllValues().size());
        assertThat(quizCaptor.getAllValues())
                .allSatisfy(quiz -> assertThat(quiz.questions())
                        .allSatisfy(q -> {
                            assertThat(q.options().size()).isGreaterThanOrEqualTo(2);
                            assertThat(q.options())
                                    .extracting(PracticeModuleService.QuizOption::id)
                                    .contains(q.correctOptionId());
                        }));

        ArgumentCaptor<LearningModuleService.UpsertRagDocumentRequest> ragCaptor =
                ArgumentCaptor.forClass(LearningModuleService.UpsertRagDocumentRequest.class);
        verify(learningService, atLeast(209)).upsertSeedRagDocument(ragCaptor.capture());

        Map<String, LearningModuleService.UpsertRagDocumentRequest> ragBySlug = ragCaptor.getAllValues().stream()
                .collect(Collectors.toMap(
                        LearningModuleService.UpsertRagDocumentRequest::algorithmSlug,
                        doc -> doc,
                        (first, second) -> first));

        assertThat(ragBySlug.keySet())
                .containsAll(catalogEntries.stream()
                        .map(AlgorithmCatalogLoader.CatalogEntry::slug)
                        .toList());
        assertThat(ragBySlug.get("dijkstra").contentMarkdown()).contains("Complexity & Pitfalls");
        assertThat(ragCaptor.getAllValues())
                .allSatisfy(doc -> {
                    assertThat(doc.title()).isNotBlank().hasSizeLessThanOrEqualTo(200);
                    assertThat(doc.algorithmSlug()).matches("^[a-z0-9-]+$");
                    assertThat(doc.contentMarkdown()).isNotBlank();
                });
    }

    private void assertSupportedSignature(String methodSignature) {
        Matcher matcher = SIGNATURE_PATTERN.matcher(methodSignature);
        assertThat(matcher.matches()).as("Signature %s", methodSignature).isTrue();
        String returnType = matcher.group(1).trim().replaceAll("\\s+", "");
        assertThat(SUPPORTED_HARNESS_TYPES).contains(returnType);
        String rawParams = matcher.group(2).trim();
        if (rawParams.isEmpty()) {
            return;
        }
        for (String param : rawParams.split(",")) {
            String trimmed = param.trim();
            int lastSpace = trimmed.lastIndexOf(' ');
            assertThat(lastSpace).isPositive();
            String type = trimmed.substring(0, lastSpace).trim().replaceAll("\\s+", "");
            assertThat(SUPPORTED_HARNESS_TYPES).contains(type);
        }
    }
}
