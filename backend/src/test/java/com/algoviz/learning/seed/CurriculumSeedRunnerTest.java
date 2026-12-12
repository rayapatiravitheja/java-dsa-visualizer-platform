package com.algoviz.learning.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

class CurriculumSeedRunnerTest {

    @Test
    void loadsAllVerifiedRagMarkdownDocumentsDeterministically() {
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

        ArgumentCaptor<LearningModuleService.UpsertRagDocumentRequest> ragCaptor =
                ArgumentCaptor.forClass(LearningModuleService.UpsertRagDocumentRequest.class);
        verify(learningService, atLeast(17)).upsertSeedRagDocument(ragCaptor.capture());
        verify(practiceService, atLeast(2)).upsertSeedChallenge(any(), any());
        verify(practiceService, atLeast(2)).upsertSeedQuiz(any(), any());

        List<String> slugs = ragCaptor.getAllValues().stream()
                .map(LearningModuleService.UpsertRagDocumentRequest::algorithmSlug)
                .toList();
        assertThat(slugs)
                .contains(
                        "bubble-sort",
                        "quick-sort",
                        "merge-sort",
                        "binary-search",
                        "bst",
                        "heap",
                        "bfs",
                        "dfs",
                        "dijkstra",
                        "hash-map-two-pointers");
        assertThat(ragCaptor.getAllValues())
                .allSatisfy(doc -> assertThat(doc.title()).isNotBlank())
                .allSatisfy(doc -> assertThat(doc.contentMarkdown()).isNotBlank());
    }
}
