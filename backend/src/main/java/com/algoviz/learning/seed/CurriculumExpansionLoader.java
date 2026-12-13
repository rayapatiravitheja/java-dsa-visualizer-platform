package com.algoviz.learning.seed;

import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.practice.domain.ChallengeDifficulty;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class CurriculumExpansionLoader {

    private static final String EXPANSION_PATH = "curriculum/curriculum-expansion.json";

    public record CurriculumExpansionData(List<CourseSeed> courses) {
        public CurriculumExpansionData {
            courses = courses == null ? List.of() : List.copyOf(courses);
        }
    }

    public record CourseSeed(
            String slug,
            String title,
            String description,
            CourseDifficulty difficulty,
            int sortOrder,
            List<TopicSeed> topics) {
        public CourseSeed {
            topics = topics == null ? List.of() : List.copyOf(topics);
        }
    }

    public record TopicSeed(
            String slug,
            String title,
            String description,
            int sortOrder,
            List<LessonSeed> lessons,
            List<ChallengeSeed> challenges,
            List<QuizSeed> quizzes) {
        public TopicSeed {
            lessons = lessons == null ? List.of() : List.copyOf(lessons);
            challenges = challenges == null ? List.of() : List.copyOf(challenges);
            quizzes = quizzes == null ? List.of() : List.copyOf(quizzes);
        }
    }

    public record LessonSeed(
            String slug,
            String title,
            String contentMarkdown,
            String timeComplexity,
            String spaceComplexity,
            String referenceJavaCode,
            String linkedAlgorithmSlug,
            int sortOrder) {}

    public record ChallengeSeed(
            String slug,
            String title,
            String descriptionMarkdown,
            ChallengeDifficulty difficulty,
            String starterCode,
            String methodSignature,
            int timeLimitMs,
            int memoryLimitMb,
            List<ChallengeTestCaseSeed> testCases) {
        public ChallengeSeed {
            testCases = testCases == null ? List.of() : List.copyOf(testCases);
        }
    }

    public record ChallengeTestCaseSeed(
            int ordinal, String inputPayload, String expectedOutput, boolean isHidden, String explanation) {}

    public record QuizSeed(
            String slug, String title, String description, int passingScorePct, List<QuizQuestionSeed> questions) {
        public QuizSeed {
            questions = questions == null ? List.of() : List.copyOf(questions);
        }
    }

    public record QuizQuestionSeed(
            int ordinal,
            String questionMarkdown,
            List<QuizOptionSeed> options,
            String correctOptionId,
            String explanationMarkdown) {
        public QuizQuestionSeed {
            options = options == null ? List.of() : List.copyOf(options);
        }
    }

    public record QuizOptionSeed(String id, String text) {}

    private final CurriculumExpansionData expansionData;

    @Autowired
    public CurriculumExpansionLoader(ObjectMapper objectMapper) {
        this.expansionData = readFromClasspath(objectMapper);
    }

    private CurriculumExpansionLoader(CurriculumExpansionData expansionData) {
        this.expansionData = expansionData;
    }

    public static CurriculumExpansionLoader empty() {
        return new CurriculumExpansionLoader(new CurriculumExpansionData(List.of()));
    }

    public CurriculumExpansionData loadExpansion() {
        return expansionData;
    }

    private static CurriculumExpansionData readFromClasspath(ObjectMapper objectMapper) {
        ClassPathResource resource = new ClassPathResource(EXPANSION_PATH);
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readValue(in, CurriculumExpansionData.class);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load curriculum expansion from " + EXPANSION_PATH, ex);
        }
    }
}
