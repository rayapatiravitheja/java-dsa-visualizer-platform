package com.algoviz.learning.seed;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.service.AlgorithmCatalogLoader;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.practice.domain.ChallengeDifficulty;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@Order(2)
public class CurriculumSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CurriculumSeedRunner.class);
    private static final int MAX_RAG_TITLE_LENGTH = 200;

    private final AlgorithmModuleService algorithmService;
    private final LearningModuleService learningService;
    private final PracticeModuleService practiceService;
    private final ResourcePatternResolver resourceResolver;
    private final AlgorithmCatalogLoader catalogLoader;
    private final CurriculumExpansionLoader expansionLoader;

    public CurriculumSeedRunner(
            AlgorithmModuleService algorithmService,
            LearningModuleService learningService,
            PracticeModuleService practiceService,
            ResourcePatternResolver resourceResolver) {
        this(
                algorithmService,
                learningService,
                practiceService,
                resourceResolver,
                new AlgorithmCatalogLoader(new ObjectMapper()),
                new CurriculumExpansionLoader(new ObjectMapper()));
    }

    @Autowired
    public CurriculumSeedRunner(
            AlgorithmModuleService algorithmService,
            LearningModuleService learningService,
            PracticeModuleService practiceService,
            ResourcePatternResolver resourceResolver,
            AlgorithmCatalogLoader catalogLoader,
            CurriculumExpansionLoader expansionLoader) {
        this.algorithmService = algorithmService;
        this.learningService = learningService;
        this.practiceService = practiceService;
        this.resourceResolver = resourceResolver;
        this.catalogLoader = catalogLoader;
        this.expansionLoader = expansionLoader;
    }

    @Override
    public void run(ApplicationArguments args) {
        algorithmService.upsertSeedAlgorithms();

        var course = learningService.upsertSeedCourse(
                new LearningModuleService.UpsertCourseRequest(
                        "java-dsa-foundations",
                        "Java Data Structures & Algorithms Foundations",
                        "Master sorting, searching, linear data structures, trees, and graphs in Java 21.",
                        CourseDifficulty.BEGINNER,
                        1),
                PublishStatus.PUBLISHED);

        var sortingTopic = learningService.upsertSeedTopic(new LearningModuleService.UpsertTopicRequest(
                course.id(),
                "sorting-and-searching",
                "Sorting & Searching",
                "Compare quadratic and divide-and-conquer sorting algorithms alongside linear and binary search.",
                1,
                PublishStatus.PUBLISHED));

        var dsTopic = learningService.upsertSeedTopic(new LearningModuleService.UpsertTopicRequest(
                course.id(),
                "linear-and-tree-structures",
                "Linear & Tree Data Structures",
                "Understand stacks, queues, linked lists, binary search trees, heaps, and graph traversals.",
                2,
                PublishStatus.PUBLISHED));

        learningService.upsertSeedLesson(
                new LearningModuleService.UpsertLessonRequest(
                        sortingTopic.id(),
                        "bubble-sort-essentials",
                        "Bubble Sort Essentials",
                        """
                        # Bubble Sort
                        Bubble Sort compares adjacent elements `arr[j]` and `arr[j + 1]` and swaps them when out of order.
                        After each outer pass `i`, the largest unsorted element settles at index `n - 1 - i`.
                        Adding a `swapped` flag enables early exit in `O(n)` time when the array is already sorted.
                        """,
                        "O(n^2) worst, O(n) best",
                        "O(1)",
                        """
                        public static void bubbleSort(int[] arr) {
                            int n = arr.length;
                            for (int i = 0; i < n - 1; i++) {
                                boolean swapped = false;
                                for (int j = 0; j < n - 1 - i; j++) {
                                    if (arr[j] > arr[j + 1]) {
                                        int temp = arr[j];
                                        arr[j] = arr[j + 1];
                                        arr[j + 1] = temp;
                                        swapped = true;
                                    }
                                }
                                if (!swapped) break;
                            }
                        }""",
                        "bubble-sort",
                        1),
                PublishStatus.PUBLISHED);

        learningService.upsertSeedLesson(
                new LearningModuleService.UpsertLessonRequest(
                        sortingTopic.id(),
                        "binary-search-invariants",
                        "Binary Search Invariants",
                        """
                        # Binary Search
                        Binary Search requires a sorted array and maintains an inclusive search window `[left, right]`.
                        Computing `mid = left + (right - left) / 2` avoids integer overflow and halves the search space each iteration.
                        """,
                        "O(log n)",
                        "O(1)",
                        """
                        public static int binarySearch(int[] arr, int target) {
                            int left = 0, right = arr.length - 1;
                            while (left <= right) {
                                int mid = left + (right - left) / 2;
                                if (arr[mid] == target) return mid;
                                if (arr[mid] < target) left = mid + 1;
                                else right = mid - 1;
                            }
                            return -1;
                        }""",
                        "binary-search",
                        2),
                PublishStatus.PUBLISHED);

        learningService.upsertSeedLesson(
                new LearningModuleService.UpsertLessonRequest(
                        dsTopic.id(),
                        "stack-and-queue-basics",
                        "Stacks & Queues in Java",
                        """
                        # Stacks & Queues
                        A Stack enforces Last-In-First-Out (LIFO) semantics (`push`/`pop`), while a Queue enforces First-In-First-Out (FIFO) (`enqueue`/`dequeue`).
                        In modern Java, prefer `ArrayDeque` over the legacy synchronized `Stack` class.
                        """,
                        "O(1) per operation",
                        "O(n)",
                        """
                        Deque<Integer> stack = new ArrayDeque<>();
                        stack.push(10);
                        int top = stack.pop();""",
                        "stack",
                        1),
                PublishStatus.PUBLISHED);

        practiceService.upsertSeedChallenge(
                new PracticeModuleService.UpsertChallengeRequest(
                        sortingTopic.id(),
                        "two-sum-java",
                        "Two Sum",
                        "Given an integer array `nums` and an integer `target`, return indices of the two numbers that add up to `target`.",
                        ChallengeDifficulty.EASY,
                        """
                        import java.util.*;
                        public class Solution {
                            public int[] twoSum(int[] nums, int target) {
                                // Implement O(n) HashMap solution
                                return new int[] {};
                            }
                        }""",
                        "int[] twoSum(int[] nums, int target)",
                        3000,
                        256,
                        List.of(
                                new PracticeModuleService.TestCaseInput(
                                        1, "2,7,11,15|9", "[0,1]", false, "2 + 7 == 9"),
                                new PracticeModuleService.TestCaseInput(
                                        2, "3,2,4|6", "[1,2]", false, "2 + 4 == 6"),
                                new PracticeModuleService.TestCaseInput(
                                        3, "3,3|6", "[0,1]", true, null))),
                PublishStatus.PUBLISHED);

        practiceService.upsertSeedQuiz(
                new PracticeModuleService.UpsertQuizRequest(
                        sortingTopic.id(),
                        "sorting-searching-fundamentals",
                        "Sorting & Searching Fundamentals",
                        "Assess Big-O complexity and loop invariants for core sorting and searching algorithms.",
                        70,
                        List.of(
                                new PracticeModuleService.QuizQuestionInput(
                                        1,
                                        "What is the best-case time complexity of Bubble Sort with an early-exit `swapped` flag?",
                                        List.of(
                                                new PracticeModuleService.QuizOption("a", "O(n)"),
                                                new PracticeModuleService.QuizOption("b", "O(n log n)"),
                                                new PracticeModuleService.QuizOption("c", "O(n^2)")),
                                        "a",
                                        "On an already sorted array, the first pass performs n-1 comparisons with zero swaps and breaks."),
                                new PracticeModuleService.QuizQuestionInput(
                                        2,
                                        "Which precondition is mandatory for standard Binary Search?",
                                        List.of(
                                                new PracticeModuleService.QuizOption("a", "Unique elements only"),
                                                new PracticeModuleService.QuizOption("b", "Sorted array order"),
                                                new PracticeModuleService.QuizOption("c", "Power-of-two length")),
                                        "b",
                                        "Binary Search relies on monotonic sorted ordering to discard half of the array each step."))),
                PublishStatus.PUBLISHED);

        practiceService.upsertSeedChallenge(
                new PracticeModuleService.UpsertChallengeRequest(
                        dsTopic.id(),
                        "valid-parentheses-java",
                        "Valid Parentheses",
                        "Given a string `s` containing just `'('`, `')'`, `'{'`, `'}'`, `'['` and `']'`, return `true` if brackets match in proper LIFO order using a Stack.",
                        ChallengeDifficulty.EASY,
                        """
                        import java.util.*;
                        public class Solution {
                            public boolean isValid(String s) {
                                // Implement O(n) Stack solution using ArrayDeque
                                return false;
                            }
                        }""",
                        "boolean isValid(String s)",
                        3000,
                        256,
                        List.of(
                                new PracticeModuleService.TestCaseInput(
                                        1, "()", "true", false, "Matching parentheses"),
                                new PracticeModuleService.TestCaseInput(
                                        2, "()[]{}", "true", false, "Multiple matching pairs"),
                                new PracticeModuleService.TestCaseInput(
                                        3, "(]", "false", true, null),
                                new PracticeModuleService.TestCaseInput(
                                        4, "([{}])", "true", true, null))),
                PublishStatus.PUBLISHED);

        practiceService.upsertSeedQuiz(
                new PracticeModuleService.UpsertQuizRequest(
                        dsTopic.id(),
                        "linear-and-tree-structures-quiz",
                        "Linear & Tree Structures Assessment",
                        "Assess Java ArrayDeque LIFO/FIFO guarantees and Binary Search Tree invariants.",
                        70,
                        List.of(
                                new PracticeModuleService.QuizQuestionInput(
                                        1,
                                        "Which Java collection is recommended over legacy `java.util.Stack` for single-threaded LIFO and FIFO operations?",
                                        List.of(
                                                new PracticeModuleService.QuizOption("a", "ArrayDeque"),
                                                new PracticeModuleService.QuizOption("b", "Vector"),
                                                new PracticeModuleService.QuizOption("c", "Hashtable")),
                                        "a",
                                        "ArrayDeque avoids per-operation synchronization lock overhead and outperforms LinkedList for queues/stacks."),
                                new PracticeModuleService.QuizQuestionInput(
                                        2,
                                        "Which traversal visits keys of a valid Binary Search Tree in ascending sorted order?",
                                        List.of(
                                                new PracticeModuleService.QuizOption("a", "Preorder"),
                                                new PracticeModuleService.QuizOption("b", "Inorder"),
                                                new PracticeModuleService.QuizOption("c", "Level-order BFS")),
                                        "b",
                                        "Inorder traversal visits left subtree, node, then right subtree, yielding non-decreasing sorted keys."))),
                PublishStatus.PUBLISHED);

        seedCurriculumExpansion();

        int ragDocsLoaded = seedStandaloneRagCorpus();
        log.info("Idempotent Git-seeded DSA curriculum loaded ({} standalone RAG docs)", ragDocsLoaded);
    }

    private void seedCurriculumExpansion() {
        for (CurriculumExpansionLoader.CourseSeed courseSeed :
                expansionLoader.loadExpansion().courses()) {
            var course = learningService.upsertSeedCourse(
                    new LearningModuleService.UpsertCourseRequest(
                            courseSeed.slug(),
                            courseSeed.title(),
                            courseSeed.description(),
                            courseSeed.difficulty(),
                            courseSeed.sortOrder()),
                    PublishStatus.PUBLISHED);

            for (CurriculumExpansionLoader.TopicSeed topicSeed : courseSeed.topics()) {
                var topic = learningService.upsertSeedTopic(new LearningModuleService.UpsertTopicRequest(
                        course.id(),
                        topicSeed.slug(),
                        topicSeed.title(),
                        topicSeed.description(),
                        topicSeed.sortOrder(),
                        PublishStatus.PUBLISHED));

                for (CurriculumExpansionLoader.LessonSeed lessonSeed : topicSeed.lessons()) {
                    learningService.upsertSeedLesson(
                            new LearningModuleService.UpsertLessonRequest(
                                    topic.id(),
                                    lessonSeed.slug(),
                                    lessonSeed.title(),
                                    lessonSeed.contentMarkdown(),
                                    lessonSeed.timeComplexity(),
                                    lessonSeed.spaceComplexity(),
                                    lessonSeed.referenceJavaCode(),
                                    lessonSeed.linkedAlgorithmSlug(),
                                    lessonSeed.sortOrder()),
                            PublishStatus.PUBLISHED);
                }

                for (CurriculumExpansionLoader.ChallengeSeed challengeSeed : topicSeed.challenges()) {
                    List<PracticeModuleService.TestCaseInput> testCases = challengeSeed.testCases().stream()
                            .map(tc -> new PracticeModuleService.TestCaseInput(
                                    tc.ordinal(),
                                    tc.inputPayload(),
                                    tc.expectedOutput(),
                                    tc.isHidden(),
                                    tc.explanation()))
                            .toList();
                    practiceService.upsertSeedChallenge(
                            new PracticeModuleService.UpsertChallengeRequest(
                                    topic.id(),
                                    challengeSeed.slug(),
                                    challengeSeed.title(),
                                    challengeSeed.descriptionMarkdown(),
                                    challengeSeed.difficulty(),
                                    challengeSeed.starterCode(),
                                    challengeSeed.methodSignature(),
                                    challengeSeed.timeLimitMs(),
                                    challengeSeed.memoryLimitMb(),
                                    testCases),
                            PublishStatus.PUBLISHED);
                }

                for (CurriculumExpansionLoader.QuizSeed quizSeed : topicSeed.quizzes()) {
                    List<PracticeModuleService.QuizQuestionInput> questions = quizSeed.questions().stream()
                            .map(q -> new PracticeModuleService.QuizQuestionInput(
                                    q.ordinal(),
                                    q.questionMarkdown(),
                                    q.options().stream()
                                            .map(opt -> new PracticeModuleService.QuizOption(opt.id(), opt.text()))
                                            .toList(),
                                    q.correctOptionId(),
                                    q.explanationMarkdown()))
                            .toList();
                    practiceService.upsertSeedQuiz(
                            new PracticeModuleService.UpsertQuizRequest(
                                    topic.id(),
                                    quizSeed.slug(),
                                    quizSeed.title(),
                                    quizSeed.description(),
                                    quizSeed.passingScorePct(),
                                    questions),
                            PublishStatus.PUBLISHED);
                }
            }
        }
    }

    private int seedStandaloneRagCorpus() {
        try {
            Resource[] resources = resourceResolver.getResources("classpath*:curriculum/rag/*.md");
            Arrays.sort(
                    resources,
                    Comparator.comparing(r -> r.getFilename() != null ? r.getFilename() : ""));
            Set<String> deepRagSlugs = new HashSet<>();
            int count = 0;
            for (Resource resource : resources) {
                String filename = resource.getFilename();
                if (filename == null || !filename.endsWith(".md")) {
                    continue;
                }
                String slug = filename.substring(0, filename.length() - 3);
                String markdown = resource.getContentAsString(StandardCharsets.UTF_8).trim();
                if (markdown.isEmpty()) {
                    continue;
                }
                String title = truncateTitle(extractMarkdownTitle(markdown, slug));
                learningService.upsertSeedRagDocument(
                        new LearningModuleService.UpsertRagDocumentRequest(slug, title, markdown));
                deepRagSlugs.add(slug);
                count++;
            }

            for (AlgorithmCatalogLoader.CatalogEntry entry : catalogLoader.loadCatalog()) {
                if (deepRagSlugs.contains(entry.slug())) {
                    continue;
                }
                String title = truncateTitle(entry.name() != null && !entry.name().isBlank()
                        ? entry.name().trim()
                        : entry.slug());
                String markdown = buildCatalogRagMarkdown(entry);
                learningService.upsertSeedRagDocument(
                        new LearningModuleService.UpsertRagDocumentRequest(entry.slug(), title, markdown));
                count++;
            }
            return count;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load verified curriculum/rag markdown corpus", ex);
        }
    }

    private String buildCatalogRagMarkdown(AlgorithmCatalogLoader.CatalogEntry entry) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(entry.name()).append("\n\n");
        sb.append("**Category:** ").append(entry.category());
        if (entry.subCategory() != null && !entry.subCategory().isBlank()) {
            sb.append(" | **Subcategory:** ").append(entry.subCategory().trim());
        }
        sb.append("\n");
        sb.append("**Complexity:** Time `")
                .append(entry.timeComplexity())
                .append("`, Space `")
                .append(entry.spaceComplexity())
                .append("`\n\n");
        sb.append(entry.description().trim());
        if (entry.javaNote() != null && !entry.javaNote().isBlank()) {
            sb.append("\n\n**Java 21 Implementation Note:** ").append(entry.javaNote().trim());
        }
        return sb.toString();
    }

    private String truncateTitle(String title) {
        String trimmed = title.trim();
        if (trimmed.length() <= MAX_RAG_TITLE_LENGTH) {
            return trimmed;
        }
        return trimmed.substring(0, MAX_RAG_TITLE_LENGTH);
    }

    private String extractMarkdownTitle(String markdown, String fallbackSlug) {
        String firstLine = markdown.lines().findFirst().orElse("").trim();
        if (firstLine.startsWith("#")) {
            String stripped = firstLine.replaceFirst("^#+\\s*", "").trim();
            if (!stripped.isEmpty()) {
                return stripped;
            }
        }
        return fallbackSlug;
    }
}
