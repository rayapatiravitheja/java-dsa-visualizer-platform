package com.algoviz.practice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.core.exception.ApiException;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.execution.domain.ExecutionJobType;
import com.algoviz.execution.domain.ExecutionStatus;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.practice.domain.ChallengeDifficulty;
import com.algoviz.practice.domain.ChallengeSubmissionEntity;
import com.algoviz.practice.domain.ChallengeTestCaseEntity;
import com.algoviz.practice.domain.CodingChallengeEntity;
import com.algoviz.practice.domain.QuizAttemptEntity;
import com.algoviz.practice.domain.QuizEntity;
import com.algoviz.practice.domain.QuizQuestionEntity;
import com.algoviz.practice.domain.SubmissionVerdict;
import com.algoviz.practice.repository.ChallengeSubmissionRepository;
import com.algoviz.practice.repository.ChallengeTestCaseRepository;
import com.algoviz.practice.repository.CodingChallengeRepository;
import com.algoviz.practice.repository.QuizAttemptRepository;
import com.algoviz.practice.repository.QuizQuestionRepository;
import com.algoviz.practice.repository.QuizRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class PracticeServiceTest {

    @Mock
    private CodingChallengeRepository challengeRepository;

    @Mock
    private ChallengeTestCaseRepository testCaseRepository;

    @Mock
    private ChallengeSubmissionRepository submissionRepository;

    @Mock
    private QuizRepository quizRepository;

    @Mock
    private QuizQuestionRepository questionRepository;

    @Mock
    private QuizAttemptRepository attemptRepository;

    @Mock
    private LearningModuleService learningService;

    @Mock
    private ExecutionModuleService executionService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PracticeServiceImpl practiceService;

    @BeforeEach
    void setUp() {
        practiceService = new PracticeServiceImpl(
                challengeRepository,
                testCaseRepository,
                submissionRepository,
                quizRepository,
                questionRepository,
                attemptRepository,
                learningService,
                executionService,
                new ObjectMapper(),
                eventPublisher);
    }

    @Test
    void getChallengeReturnsPublicTestsOnlyAndExcludesHiddenTests() {
        UUID challengeId = UUID.randomUUID();
        CodingChallengeEntity challenge = new CodingChallengeEntity();
        setField(challenge, "id", challengeId);
        challenge.setSlug("two-sum");
        challenge.setTitle("Two Sum");
        challenge.setDescriptionMarkdown("Find indices");
        challenge.setDifficulty(ChallengeDifficulty.EASY);
        challenge.setStarterCode("class Solution {}");
        challenge.setMethodSignature("int[] twoSum(int[] nums, int target)");
        challenge.setStatus(PublishStatus.PUBLISHED);

        ChallengeTestCaseEntity pub = new ChallengeTestCaseEntity();
        pub.setChallengeId(challengeId);
        pub.setOrdinal(1);
        pub.setInputPayload("[2,7,11,15],9");
        pub.setExpectedOutput("[0,1]");
        pub.setHidden(false);

        when(challengeRepository.findBySlugAndStatus("two-sum", PublishStatus.PUBLISHED))
                .thenReturn(Optional.of(challenge));
        when(testCaseRepository.findByChallengeIdAndHiddenFalseOrderByOrdinalAsc(challengeId))
                .thenReturn(List.of(pub));

        PracticeModuleService.ChallengeDetailResponse detail = practiceService.getChallengeBySlug("two-sum");

        assertThat(detail.publicTestCases()).hasSize(1);
        assertThat(detail.publicTestCases().get(0).inputPayload()).isEqualTo("[2,7,11,15],9");
        verify(testCaseRepository).findByChallengeIdAndHiddenFalseOrderByOrdinalAsc(challengeId);
    }

    @Test
    void publishChallengeFailsWithoutPublicTestCase() {
        UUID challengeId = UUID.randomUUID();
        CodingChallengeEntity challenge = new CodingChallengeEntity();
        setField(challenge, "id", challengeId);
        when(challengeRepository.findById(challengeId)).thenReturn(Optional.of(challenge));
        when(testCaseRepository.countByChallengeIdAndHiddenFalse(challengeId)).thenReturn(0L);

        assertThatThrownBy(() -> practiceService.setChallengePublishStatus(challengeId, PublishStatus.PUBLISHED))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void submitQuizGradesAnswersAccuratelyAndPersistsAttempt() {
        UUID userId = UUID.randomUUID();
        UUID quizId = UUID.randomUUID();
        UUID q1Id = UUID.randomUUID();
        UUID q2Id = UUID.randomUUID();

        QuizEntity quiz = new QuizEntity();
        setField(quiz, "id", quizId);
        quiz.setSlug("sorting-quiz");
        quiz.setTitle("Sorting Basics");
        quiz.setPassingScorePct(50);
        quiz.setStatus(PublishStatus.PUBLISHED);

        QuizQuestionEntity q1 = new QuizQuestionEntity();
        setField(q1, "id", q1Id);
        q1.setQuizId(quizId);
        q1.setOrdinal(1);
        q1.setCorrectOptionId("a");
        q1.setExplanationMarkdown("O(n^2)");

        QuizQuestionEntity q2 = new QuizQuestionEntity();
        setField(q2, "id", q2Id);
        q2.setQuizId(quizId);
        q2.setOrdinal(2);
        q2.setCorrectOptionId("b");
        q2.setExplanationMarkdown("Merge sort is stable");

        when(quizRepository.findBySlugAndStatus("sorting-quiz", PublishStatus.PUBLISHED))
                .thenReturn(Optional.of(quiz));
        when(questionRepository.findByQuizIdOrderByOrdinalAsc(quizId)).thenReturn(List.of(q1, q2));
        when(attemptRepository.save(any())).thenAnswer(inv -> {
            QuizAttemptEntity attempt = inv.getArgument(0);
            setField(attempt, "id", UUID.randomUUID());
            return attempt;
        });

        PracticeModuleService.QuizAttemptResultResponse result = practiceService.submitQuiz(
                userId,
                "sorting-quiz",
                new PracticeModuleService.QuizSubmitRequest(
                        Map.of(q1Id.toString(), "a", q2Id.toString(), "wrong")));

        assertThat(result.correctCount()).isEqualTo(1);
        assertThat(result.totalQuestions()).isEqualTo(2);
        assertThat(result.scorePct()).isEqualTo(50);
        assertThat(result.passed()).isTrue();
    }

    @Test
    void createChallengeRejectsUnknownTopicIdWithNotFound() {
        UUID missingTopic = UUID.randomUUID();
        when(learningService.topicExists(missingTopic)).thenReturn(false);

        PracticeModuleService.UpsertChallengeRequest req = new PracticeModuleService.UpsertChallengeRequest(
                missingTopic,
                "two-sum",
                "Two Sum",
                "Find two indices",
                ChallengeDifficulty.EASY,
                "class Solution {}",
                "int[] twoSum(int[] nums, int target)",
                3000,
                256,
                List.of(new PracticeModuleService.TestCaseInput(1, "1,2|3", "[0,1]", false, null)));

        assertThatThrownBy(() -> practiceService.createChallenge(UUID.randomUUID(), req))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void submitQuizRejectsInvalidOrMissingOptionSelections() {
        UUID userId = UUID.randomUUID();
        UUID quizId = UUID.randomUUID();
        UUID q1Id = UUID.randomUUID();

        QuizEntity quiz = new QuizEntity();
        setField(quiz, "id", quizId);
        quiz.setSlug("sorting-quiz");
        quiz.setPassingScorePct(70);
        quiz.setStatus(PublishStatus.PUBLISHED);

        QuizQuestionEntity q1 = new QuizQuestionEntity();
        setField(q1, "id", q1Id);
        q1.setQuizId(quizId);
        q1.setOrdinal(1);
        q1.setOptionsJson("[{\"id\":\"a\",\"text\":\"O(n)\"},{\"id\":\"b\",\"text\":\"O(n^2)\"}]");
        q1.setCorrectOptionId("b");
        q1.setExplanationMarkdown("Nested loop");

        when(quizRepository.findBySlugAndStatus("sorting-quiz", PublishStatus.PUBLISHED))
                .thenReturn(Optional.of(quiz));
        when(questionRepository.findByQuizIdOrderByOrdinalAsc(quizId)).thenReturn(List.of(q1));

        assertThatThrownBy(() -> practiceService.submitQuiz(
                        userId, "sorting-quiz", new PracticeModuleService.QuizSubmitRequest(Map.of())))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> practiceService.submitQuiz(
                        userId,
                        "sorting-quiz",
                        new PracticeModuleService.QuizSubmitRequest(Map.of(q1Id.toString(), "z"))))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void findPublishedChallengeContextExcludesDrafts() {
        UUID challengeId = UUID.randomUUID();
        when(challengeRepository.findByIdAndStatus(challengeId, PublishStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThat(practiceService.findPublishedChallengeContext(challengeId)).isEmpty();
    }

    @Test
    void onExecutionCompletedUpdatesChallengeSubmissionVerdictAndPublishesAcceptedEvent() {
        UUID userId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();

        ChallengeSubmissionEntity sub = new ChallengeSubmissionEntity();
        sub.setUserId(userId);
        sub.setChallengeId(challengeId);
        sub.setExecutionJobId(jobId);
        sub.setTotalTests(3);
        sub.setVerdict(SubmissionVerdict.PENDING);

        when(submissionRepository.findByExecutionJobId(jobId)).thenReturn(Optional.of(sub));
        when(submissionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        practiceService.onExecutionCompleted(new ExecutionModuleService.ExecutionCompletedEvent(
                jobId,
                ExecutionJobType.CHALLENGE,
                userId,
                challengeId,
                ExecutionStatus.COMPLETED,
                42,
                Map.of("passedTests", 3, "totalTests", 3, "verdict", "ACCEPTED")));

        assertThat(sub.getVerdict()).isEqualTo(SubmissionVerdict.ACCEPTED);
        assertThat(sub.getPassedTests()).isEqualTo(3);
        assertThat(sub.getExecutionTimeMs()).isEqualTo(42);
        verify(eventPublisher).publishEvent(new PracticeModuleService.ChallengeAcceptedEvent(userId, challengeId));
    }

    @Test
    void getQuizBySlugResolvesPublishedQuizByTopicSlugFallback() {
        UUID topicId = UUID.randomUUID();
        UUID quizId = UUID.randomUUID();
        QuizEntity quiz = new QuizEntity();
        setField(quiz, "id", quizId);
        quiz.setTopicId(topicId);
        quiz.setSlug("sorting-searching-fundamentals");
        quiz.setTitle("Sorting & Searching Fundamentals");
        quiz.setPassingScorePct(70);
        quiz.setStatus(PublishStatus.PUBLISHED);

        when(quizRepository.findBySlugAndStatus("sorting-and-searching", PublishStatus.PUBLISHED))
                .thenReturn(Optional.empty());
        when(learningService.findTopicBySlug("sorting-and-searching"))
                .thenReturn(Optional.of(new LearningModuleService.TopicSnapshot(
                        topicId, "sorting-and-searching", "Sorting & Searching", List.of())));
        when(quizRepository.findByTopicIdAndStatus(topicId, PublishStatus.PUBLISHED))
                .thenReturn(List.of(quiz));
        when(questionRepository.findByQuizIdOrderByOrdinalAsc(quizId)).thenReturn(List.of());

        PracticeModuleService.QuizDetailResponse detail = practiceService.getQuizBySlug("sorting-and-searching");
        assertThat(detail.slug()).isEqualTo("sorting-searching-fundamentals");
        assertThat(detail.title()).isEqualTo("Sorting & Searching Fundamentals");
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
