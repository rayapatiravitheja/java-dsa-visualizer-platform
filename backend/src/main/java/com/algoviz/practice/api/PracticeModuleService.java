package com.algoviz.practice.api;

import com.algoviz.core.web.PagedResponse;
import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.domain.ChallengeDifficulty;
import com.algoviz.practice.domain.SubmissionVerdict;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface PracticeModuleService {

    record ChallengeSummary(
            UUID id, String slug, String title, ChallengeDifficulty difficulty, String topicSlug, boolean solved) {}

    record PublicTestCase(int ordinal, String inputPayload, String expectedOutput, String explanation) {}

    record ChallengeDetailResponse(
            UUID id,
            String slug,
            String title,
            String descriptionMarkdown,
            ChallengeDifficulty difficulty,
            String starterCode,
            String methodSignature,
            int timeLimitMs,
            int memoryLimitMb,
            List<PublicTestCase> publicTestCases) {}

    record ChallengeSubmitRequest(@NotBlank @Size(min = 1, max = 65536) String sourceCode) {}

    record SubmissionAcceptedResponse(UUID submissionId, UUID jobId, SubmissionVerdict verdict) {}

    record ChallengeSubmissionItem(
            UUID id,
            UUID executionJobId,
            SubmissionVerdict verdict,
            int passedTests,
            int totalTests,
            Integer executionTimeMs,
            Instant submittedAt) {}

    record TestCaseInput(
            @NotNull Integer ordinal,
            @NotNull String inputPayload,
            @NotNull String expectedOutput,
            @NotNull Boolean isHidden,
            String explanation) {}

    record UpsertChallengeRequest(
            @NotNull UUID topicId,
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") @Size(max = 120) String slug,
            @NotBlank @Size(max = 200) String title,
            @NotBlank String descriptionMarkdown,
            @NotNull ChallengeDifficulty difficulty,
            @NotBlank String starterCode,
            @NotBlank String methodSignature,
            @Min(500) @Max(10000) Integer timeLimitMs,
            @Min(64) @Max(512) Integer memoryLimitMb,
            @NotEmpty @Valid List<TestCaseInput> testCases) {}

    record InstructorChallengeResponse(
            UUID id, String slug, String title, PublishStatus status, int testCasesCount) {}

    record QuizOption(String id, String text) {}

    record QuizQuestionView(UUID id, int ordinal, String questionMarkdown, List<QuizOption> options) {}

    record QuizDetailResponse(
            UUID id, String slug, String title, String description, int passingScorePct, List<QuizQuestionView> questions) {}

    record QuizSubmitRequest(@NotNull Map<String, String> answers) {}

    record QuizQuestionFeedback(
            UUID questionId,
            String selectedOptionId,
            String correctOptionId,
            boolean isCorrect,
            String explanationMarkdown) {}

    record QuizAttemptResultResponse(
            UUID attemptId,
            int scorePct,
            int correctCount,
            int totalQuestions,
            boolean passed,
            Instant submittedAt,
            List<QuizQuestionFeedback> feedback) {}

    record QuizSummaryResponse(UUID id, String slug, String title, int passingScorePct, PublishStatus status) {}

    record QuizQuestionInput(
            @NotNull Integer ordinal,
            @NotBlank String questionMarkdown,
            @NotEmpty @Size(min = 2) List<QuizOption> options,
            @NotBlank String correctOptionId,
            @NotBlank String explanationMarkdown) {}

    record UpsertQuizRequest(
            @NotNull UUID topicId,
            @NotBlank @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @NotBlank String title,
            String description,
            @NotNull @Min(1) @Max(100) Integer passingScorePct,
            @NotEmpty @Valid List<QuizQuestionInput> questions) {}

    record RecentSubmissionActivity(String title, SubmissionVerdict verdict, Instant timestamp) {}

    record RecentQuizActivity(String title, boolean passed, int scorePct, Instant timestamp) {}

    record ChallengeContextSummary(UUID id, String slug, String title, String descriptionMarkdown, String starterCode) {}

    record ChallengeAcceptedEvent(UUID userId, UUID challengeId) {}

    record QuizSubmittedEvent(UUID userId, UUID quizId, boolean passed, int scorePct) {}

    PagedResponse<ChallengeSummary> listChallenges(
            UUID userId, String topicSlug, ChallengeDifficulty difficulty, Pageable pageable);

    ChallengeDetailResponse getChallengeBySlug(String slug);

    SubmissionAcceptedResponse submitChallenge(UUID userId, String slug, ChallengeSubmitRequest request);

    PagedResponse<ChallengeSubmissionItem> listUserSubmissions(UUID userId, String slug, Pageable pageable);

    // Assessments
    QuizDetailResponse getQuizBySlug(String slug);

    QuizAttemptResultResponse submitQuiz(UUID userId, String slug, QuizSubmitRequest request);

    PagedResponse<QuizAttemptResultResponse> listQuizAttempts(UUID userId, String slug, Pageable pageable);

    // Instructor facades
    InstructorChallengeResponse createChallenge(UUID actorId, UpsertChallengeRequest request);

    InstructorChallengeResponse updateChallenge(UUID id, UpsertChallengeRequest request);

    InstructorChallengeResponse setChallengePublishStatus(UUID id, PublishStatus status);

    QuizSummaryResponse createQuiz(UUID actorId, UpsertQuizRequest request);

    QuizSummaryResponse updateQuiz(UUID id, UpsertQuizRequest request);

    QuizSummaryResponse setQuizPublishStatus(UUID id, PublishStatus status);

    // Analytics & AI context facades
    long countPublishedChallenges();

    Set<UUID> findSolvedChallengeIdsByUser(UUID userId);

    List<UUID> findPublishedChallengeIdsByTopic(UUID topicId);

    Double findBestQuizScorePctForTopic(UUID userId, UUID topicId);

    boolean hasPublishedQuizForTopic(UUID topicId);

    List<RecentSubmissionActivity> findRecentSubmissions(UUID userId);

    List<RecentQuizActivity> findRecentQuizAttempts(UUID userId);

    long countPassedQuizzesByUser(UUID userId);

    long countTotalSubmissions();

    long countAcceptedSubmissions();

    Double findAverageQuizScorePct();

    Optional<ChallengeContextSummary> findChallengeContext(UUID challengeId);

    Optional<ChallengeContextSummary> findPublishedChallengeContext(UUID challengeId);

    // Seed helpers
    InstructorChallengeResponse upsertSeedChallenge(UpsertChallengeRequest request, PublishStatus status);

    QuizSummaryResponse upsertSeedQuiz(UpsertQuizRequest request, PublishStatus status);
}
