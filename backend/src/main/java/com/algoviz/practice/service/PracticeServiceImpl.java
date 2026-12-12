package com.algoviz.practice.service;

import com.algoviz.core.exception.ApiException;
import com.algoviz.core.web.PagedResponse;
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
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PracticeServiceImpl implements PracticeModuleService {

    private final CodingChallengeRepository challengeRepository;
    private final ChallengeTestCaseRepository testCaseRepository;
    private final ChallengeSubmissionRepository submissionRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final LearningModuleService learningService;
    private final ExecutionModuleService executionService;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public PracticeServiceImpl(
            CodingChallengeRepository challengeRepository,
            ChallengeTestCaseRepository testCaseRepository,
            ChallengeSubmissionRepository submissionRepository,
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            QuizAttemptRepository attemptRepository,
            LearningModuleService learningService,
            ExecutionModuleService executionService,
            ObjectMapper objectMapper,
            ApplicationEventPublisher eventPublisher) {
        this.challengeRepository = challengeRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.learningService = learningService;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public PagedResponse<ChallengeSummary> listChallenges(
            UUID userId, String topicSlug, ChallengeDifficulty difficulty, Pageable pageable) {
        UUID topicIdFilter = null;
        if (topicSlug != null && !topicSlug.isBlank()) {
            topicIdFilter = learningService
                    .findTopicBySlug(topicSlug)
                    .map(LearningModuleService.TopicSnapshot::id)
                    .orElseThrow(() -> ApiException.notFound("TOPIC_NOT_FOUND", "Topic not found: " + topicSlug));
        }
        Set<UUID> solvedIds = findSolvedChallengeIdsByUser(userId);
        Map<UUID, String> topicSlugMap = learningService.listPublishedTopicsWithLessons().stream()
                .collect(Collectors.toMap(
                        LearningModuleService.TopicSnapshot::id,
                        LearningModuleService.TopicSnapshot::slug,
                        (a, b) -> a));
        Page<CodingChallengeEntity> page =
                challengeRepository.findPublishedFiltered(topicIdFilter, difficulty, pageable);
        return PagedResponse.from(page.map(c -> new ChallengeSummary(
                c.getId(),
                c.getSlug(),
                c.getTitle(),
                c.getDifficulty(),
                topicSlugMap.getOrDefault(c.getTopicId(), "general"),
                solvedIds.contains(c.getId()))));
    }

    @Override
    public ChallengeDetailResponse getChallengeBySlug(String slug) {
        CodingChallengeEntity challenge = challengeRepository
                .findBySlugAndStatus(slug, PublishStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("CHALLENGE_NOT_FOUND", "Challenge not found"));
        List<PublicTestCase> publicCases = testCaseRepository
                .findByChallengeIdAndHiddenFalseOrderByOrdinalAsc(challenge.getId())
                .stream()
                .map(tc -> new PublicTestCase(
                        tc.getOrdinal(), tc.getInputPayload(), tc.getExpectedOutput(), tc.getExplanation()))
                .toList();
        return new ChallengeDetailResponse(
                challenge.getId(),
                challenge.getSlug(),
                challenge.getTitle(),
                challenge.getDescriptionMarkdown(),
                challenge.getDifficulty(),
                challenge.getStarterCode(),
                challenge.getMethodSignature(),
                challenge.getTimeLimitMs(),
                challenge.getMemoryLimitMb(),
                publicCases);
    }

    @Override
    @Transactional
    public SubmissionAcceptedResponse submitChallenge(UUID userId, String slug, ChallengeSubmitRequest request) {
        CodingChallengeEntity challenge = challengeRepository
                .findBySlugAndStatus(slug, PublishStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("CHALLENGE_NOT_FOUND", "Challenge not found"));
        List<ChallengeTestCaseEntity> allCases =
                testCaseRepository.findByChallengeIdOrderByOrdinalAsc(challenge.getId());
        if (allCases.isEmpty()) {
            throw ApiException.unprocessable("CHALLENGE_NO_TESTS", "Challenge has no configured test cases");
        }
        List<ExecutionModuleService.SandboxTestSpec> specs = allCases.stream()
                .map(tc -> new ExecutionModuleService.SandboxTestSpec(
                        tc.getOrdinal(), tc.getInputPayload(), tc.getExpectedOutput(), tc.isHidden()))
                .toList();
        ExecutionModuleService.ExecutionAcceptedResponse exec = executionService.enqueueChallenge(
                userId,
                request.sourceCode(),
                new ExecutionModuleService.ChallengeJobPayload(
                        challenge.getId(),
                        challenge.getMethodSignature(),
                        challenge.getTimeLimitMs(),
                        challenge.getMemoryLimitMb(),
                        specs));

        ChallengeSubmissionEntity submission = new ChallengeSubmissionEntity();
        submission.setUserId(userId);
        submission.setChallengeId(challenge.getId());
        submission.setExecutionJobId(exec.jobId());
        submission.setSourceCode(request.sourceCode());
        submission.setVerdict(SubmissionVerdict.PENDING);
        submission.setTotalTests(allCases.size());
        ChallengeSubmissionEntity saved = submissionRepository.save(submission);
        return new SubmissionAcceptedResponse(saved.getId(), exec.jobId(), saved.getVerdict());
    }

    @EventListener
    @Transactional
    public void onExecutionCompleted(ExecutionModuleService.ExecutionCompletedEvent event) {
        if (event.jobType() != ExecutionJobType.CHALLENGE) {
            return;
        }
        ChallengeSubmissionEntity submission =
                submissionRepository.findByExecutionJobId(event.jobId()).orElse(null);
        if (submission == null) {
            return;
        }
        SubmissionVerdict verdict = mapVerdict(event.status());
        submission.setVerdict(verdict);
        Map<String, Object> summary = event.verdictSummary();
        if (summary != null) {
            if (summary.get("passedTests") instanceof Number passed) {
                submission.setPassedTests(passed.intValue());
            }
            if (summary.get("totalTests") instanceof Number total) {
                submission.setTotalTests(total.intValue());
            }
        }
        submission.setExecutionTimeMs(event.executionTimeMs());
        submissionRepository.save(submission);
        if (verdict == SubmissionVerdict.ACCEPTED) {
            eventPublisher.publishEvent(
                    new ChallengeAcceptedEvent(submission.getUserId(), submission.getChallengeId()));
        }
    }

    private SubmissionVerdict mapVerdict(ExecutionStatus status) {
        return switch (status) {
            case COMPLETED -> SubmissionVerdict.ACCEPTED;
            case WRONG_ANSWER -> SubmissionVerdict.WRONG_ANSWER;
            case COMPILE_ERROR -> SubmissionVerdict.COMPILE_ERROR;
            case TIMEOUT -> SubmissionVerdict.TIMEOUT;
            case SECURITY_VIOLATION -> SubmissionVerdict.SECURITY_VIOLATION;
            default -> SubmissionVerdict.RUNTIME_ERROR;
        };
    }

    @Override
    public PagedResponse<ChallengeSubmissionItem> listUserSubmissions(UUID userId, String slug, Pageable pageable) {
        CodingChallengeEntity challenge = challengeRepository
                .findBySlugAndStatus(slug, PublishStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("CHALLENGE_NOT_FOUND", "Challenge not found"));
        return PagedResponse.from(submissionRepository
                .findByUserIdAndChallengeIdOrderBySubmittedAtDesc(userId, challenge.getId(), pageable)
                .map(s -> new ChallengeSubmissionItem(
                        s.getId(),
                        s.getExecutionJobId(),
                        s.getVerdict(),
                        s.getPassedTests(),
                        s.getTotalTests(),
                        s.getExecutionTimeMs(),
                        s.getSubmittedAt())));
    }

    @Override
    public QuizDetailResponse getQuizBySlug(String slug) {
        QuizEntity quiz = resolvePublishedQuiz(slug);
        List<QuizQuestionView> questions = questionRepository.findByQuizIdOrderByOrdinalAsc(quiz.getId()).stream()
                .map(q -> new QuizQuestionView(
                        q.getId(), q.getOrdinal(), q.getQuestionMarkdown(), parseOptions(q.getOptionsJson())))
                .toList();
        return new QuizDetailResponse(
                quiz.getId(), quiz.getSlug(), quiz.getTitle(), quiz.getDescription(), quiz.getPassingScorePct(), questions);
    }

    @Override
    @Transactional
    public QuizAttemptResultResponse submitQuiz(UUID userId, String slug, QuizSubmitRequest request) {
        QuizEntity quiz = resolvePublishedQuiz(slug);
        List<QuizQuestionEntity> questions = questionRepository.findByQuizIdOrderByOrdinalAsc(quiz.getId());
        if (questions.isEmpty()) {
            throw ApiException.unprocessable("QUIZ_EMPTY", "Quiz has no questions");
        }

        int correctCount = 0;
        List<QuizQuestionFeedback> feedback = new ArrayList<>();
        for (QuizQuestionEntity q : questions) {
            String selected = request.answers().get(q.getId().toString());
            if (selected == null || selected.isBlank()) {
                throw ApiException.badRequest(
                        "INVALID_QUIZ_ANSWER", "Missing answer for question " + q.getOrdinal());
            }
            List<QuizOption> options = parseOptions(q.getOptionsJson());
            if (!options.isEmpty() && options.stream().noneMatch(opt -> opt.id().equals(selected))) {
                throw ApiException.badRequest(
                        "INVALID_QUIZ_ANSWER", "Invalid option selected for question " + q.getOrdinal());
            }
            boolean isCorrect = q.getCorrectOptionId().equals(selected);
            if (isCorrect) {
                correctCount++;
            }
            feedback.add(new QuizQuestionFeedback(
                    q.getId(), selected, q.getCorrectOptionId(), isCorrect, q.getExplanationMarkdown()));
        }
        int scorePct = (int) Math.round((correctCount * 100.0) / questions.size());
        boolean passed = scorePct >= quiz.getPassingScorePct();

        QuizAttemptEntity attempt = new QuizAttemptEntity();
        attempt.setUserId(userId);
        attempt.setQuizId(quiz.getId());
        attempt.setAnswersJson(writeJson(request.answers()));
        attempt.setScorePct(scorePct);
        attempt.setCorrectCount(correctCount);
        attempt.setTotalQuestions(questions.size());
        attempt.setPassed(passed);
        QuizAttemptEntity saved = attemptRepository.save(attempt);
        eventPublisher.publishEvent(new QuizSubmittedEvent(userId, quiz.getId(), passed, scorePct));

        return new QuizAttemptResultResponse(
                saved.getId(),
                saved.getScorePct(),
                saved.getCorrectCount(),
                saved.getTotalQuestions(),
                saved.isPassed(),
                saved.getSubmittedAt(),
                feedback);
    }

    @Override
    public PagedResponse<QuizAttemptResultResponse> listQuizAttempts(UUID userId, String slug, Pageable pageable) {
        QuizEntity quiz = resolvePublishedQuiz(slug);
        return PagedResponse.from(attemptRepository
                .findByUserIdAndQuizIdOrderBySubmittedAtDesc(userId, quiz.getId(), pageable)
                .map(a -> new QuizAttemptResultResponse(
                        a.getId(),
                        a.getScorePct(),
                        a.getCorrectCount(),
                        a.getTotalQuestions(),
                        a.isPassed(),
                        a.getSubmittedAt(),
                        List.of())));
    }

    private QuizEntity resolvePublishedQuiz(String slugOrTopicSlug) {
        return quizRepository
                .findBySlugAndStatus(slugOrTopicSlug, PublishStatus.PUBLISHED)
                .or(() -> learningService
                        .findTopicBySlug(slugOrTopicSlug)
                        .flatMap(topic -> quizRepository.findByTopicIdAndStatus(topic.id(), PublishStatus.PUBLISHED)
                                .stream()
                                .findFirst()))
                .orElseThrow(() -> ApiException.notFound("QUIZ_NOT_FOUND", "Quiz not found"));
    }

    @Override
    @Transactional
    public InstructorChallengeResponse createChallenge(UUID actorId, UpsertChallengeRequest request) {
        if (!learningService.topicExists(request.topicId())) {
            throw ApiException.notFound("TOPIC_NOT_FOUND", "Referenced topic not found");
        }
        if (challengeRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("CHALLENGE_SLUG_EXISTS", "Challenge slug already exists");
        }
        CodingChallengeEntity challenge = new CodingChallengeEntity();
        applyChallengeFields(challenge, request);
        challenge.setStatus(PublishStatus.DRAFT);
        challenge.setCreatedBy(actorId);
        CodingChallengeEntity saved = challengeRepository.save(challenge);
        saveTestCases(saved.getId(), request.testCases());
        return new InstructorChallengeResponse(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getStatus(), request.testCases().size());
    }

    @Override
    @Transactional
    public InstructorChallengeResponse updateChallenge(UUID id, UpsertChallengeRequest request) {
        if (!learningService.topicExists(request.topicId())) {
            throw ApiException.notFound("TOPIC_NOT_FOUND", "Referenced topic not found");
        }
        CodingChallengeEntity challenge = challengeRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("CHALLENGE_NOT_FOUND", "Challenge not found"));
        if (!challenge.getSlug().equals(request.slug()) && challengeRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("CHALLENGE_SLUG_EXISTS", "Challenge slug already exists");
        }
        applyChallengeFields(challenge, request);
        CodingChallengeEntity saved = challengeRepository.save(challenge);
        saveTestCases(saved.getId(), request.testCases());
        return new InstructorChallengeResponse(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getStatus(), request.testCases().size());
    }

    @Override
    @Transactional
    public InstructorChallengeResponse setChallengePublishStatus(UUID id, PublishStatus status) {
        CodingChallengeEntity challenge = challengeRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("CHALLENGE_NOT_FOUND", "Challenge not found"));
        if (status == PublishStatus.PUBLISHED
                && testCaseRepository.countByChallengeIdAndHiddenFalse(challenge.getId()) < 1) {
            throw ApiException.badRequest(
                    "PUBLIC_TEST_REQUIRED", "Challenge must have at least 1 public sample test case to publish");
        }
        challenge.setStatus(status);
        CodingChallengeEntity saved = challengeRepository.save(challenge);
        int count = (int) testCaseRepository.countByChallengeId(saved.getId());
        return new InstructorChallengeResponse(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getStatus(), count);
    }

    @Override
    @Transactional
    public QuizSummaryResponse createQuiz(UUID actorId, UpsertQuizRequest request) {
        if (!learningService.topicExists(request.topicId())) {
            throw ApiException.notFound("TOPIC_NOT_FOUND", "Referenced topic not found");
        }
        if (quizRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("QUIZ_SLUG_EXISTS", "Quiz slug already exists");
        }
        QuizEntity quiz = new QuizEntity();
        applyQuizFields(quiz, request);
        quiz.setStatus(PublishStatus.DRAFT);
        quiz.setCreatedBy(actorId);
        QuizEntity saved = quizRepository.save(quiz);
        saveQuizQuestions(saved.getId(), request.questions());
        return toQuizSummary(saved);
    }

    @Override
    @Transactional
    public QuizSummaryResponse updateQuiz(UUID id, UpsertQuizRequest request) {
        if (!learningService.topicExists(request.topicId())) {
            throw ApiException.notFound("TOPIC_NOT_FOUND", "Referenced topic not found");
        }
        QuizEntity quiz = quizRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("QUIZ_NOT_FOUND", "Quiz not found"));
        if (!quiz.getSlug().equals(request.slug()) && quizRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("QUIZ_SLUG_EXISTS", "Quiz slug already exists");
        }
        applyQuizFields(quiz, request);
        QuizEntity saved = quizRepository.save(quiz);
        saveQuizQuestions(saved.getId(), request.questions());
        return toQuizSummary(saved);
    }

    @Override
    @Transactional
    public QuizSummaryResponse setQuizPublishStatus(UUID id, PublishStatus status) {
        QuizEntity quiz = quizRepository
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("QUIZ_NOT_FOUND", "Quiz not found"));
        quiz.setStatus(status);
        return toQuizSummary(quizRepository.save(quiz));
    }

    @Override
    public long countPublishedChallenges() {
        return challengeRepository.countByStatus(PublishStatus.PUBLISHED);
    }

    @Override
    public Set<UUID> findSolvedChallengeIdsByUser(UUID userId) {
        return new HashSet<>(
                submissionRepository.findDistinctChallengeIdsByUserIdAndVerdict(userId, SubmissionVerdict.ACCEPTED));
    }

    @Override
    public List<UUID> findPublishedChallengeIdsByTopic(UUID topicId) {
        return challengeRepository.findByTopicIdAndStatus(topicId, PublishStatus.PUBLISHED).stream()
                .map(CodingChallengeEntity::getId)
                .toList();
    }

    @Override
    public Double findBestQuizScorePctForTopic(UUID userId, UUID topicId) {
        List<UUID> quizIds = quizRepository.findByTopicIdAndStatus(topicId, PublishStatus.PUBLISHED).stream()
                .map(QuizEntity::getId)
                .toList();
        if (quizIds.isEmpty()) {
            return null;
        }
        return attemptRepository.findByUserIdAndQuizIdIn(userId, quizIds).stream()
                .mapToInt(QuizAttemptEntity::getScorePct)
                .max()
                .stream()
                .boxed()
                .findFirst()
                .map(Integer::doubleValue)
                .orElse(null);
    }

    @Override
    public boolean hasPublishedQuizForTopic(UUID topicId) {
        return !quizRepository.findByTopicIdAndStatus(topicId, PublishStatus.PUBLISHED).isEmpty();
    }

    @Override
    public List<RecentSubmissionActivity> findRecentSubmissions(UUID userId) {
        List<ChallengeSubmissionEntity> subs = submissionRepository.findTop10ByUserIdOrderBySubmittedAtDesc(userId);
        if (subs.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> titles = challengeRepository
                .findAllById(subs.stream().map(ChallengeSubmissionEntity::getChallengeId).toList())
                .stream()
                .collect(Collectors.toMap(CodingChallengeEntity::getId, CodingChallengeEntity::getTitle));
        return subs.stream()
                .map(s -> new RecentSubmissionActivity(
                        titles.getOrDefault(s.getChallengeId(), "Challenge"), s.getVerdict(), s.getSubmittedAt()))
                .toList();
    }

    @Override
    public List<RecentQuizActivity> findRecentQuizAttempts(UUID userId) {
        List<QuizAttemptEntity> attempts = attemptRepository.findTop10ByUserIdOrderBySubmittedAtDesc(userId);
        if (attempts.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> titles = quizRepository
                .findAllById(attempts.stream().map(QuizAttemptEntity::getQuizId).toList())
                .stream()
                .collect(Collectors.toMap(QuizEntity::getId, QuizEntity::getTitle));
        return attempts.stream()
                .map(a -> new RecentQuizActivity(
                        titles.getOrDefault(a.getQuizId(), "Topic Quiz"),
                        a.isPassed(),
                        a.getScorePct(),
                        a.getSubmittedAt()))
                .toList();
    }

    @Override
    public long countPassedQuizzesByUser(UUID userId) {
        return attemptRepository.countByUserIdAndPassedTrue(userId);
    }

    @Override
    public long countTotalSubmissions() {
        return submissionRepository.count();
    }

    @Override
    public long countAcceptedSubmissions() {
        return submissionRepository.countByVerdict(SubmissionVerdict.ACCEPTED);
    }

    @Override
    public Double findAverageQuizScorePct() {
        return attemptRepository.findAverageScorePct();
    }

    @Override
    public Optional<ChallengeContextSummary> findChallengeContext(UUID challengeId) {
        return challengeRepository
                .findById(challengeId)
                .map(c -> new ChallengeContextSummary(
                        c.getId(), c.getSlug(), c.getTitle(), c.getDescriptionMarkdown(), c.getStarterCode()));
    }

    @Override
    public Optional<ChallengeContextSummary> findPublishedChallengeContext(UUID challengeId) {
        return challengeRepository
                .findByIdAndStatus(challengeId, PublishStatus.PUBLISHED)
                .map(c -> new ChallengeContextSummary(
                        c.getId(), c.getSlug(), c.getTitle(), c.getDescriptionMarkdown(), c.getStarterCode()));
    }

    @Override
    @Transactional
    public InstructorChallengeResponse upsertSeedChallenge(UpsertChallengeRequest request, PublishStatus status) {
        CodingChallengeEntity challenge =
                challengeRepository.findBySlug(request.slug()).orElseGet(CodingChallengeEntity::new);
        applyChallengeFields(challenge, request);
        challenge.setStatus(status);
        CodingChallengeEntity saved = challengeRepository.save(challenge);
        saveTestCases(saved.getId(), request.testCases());
        return new InstructorChallengeResponse(
                saved.getId(), saved.getSlug(), saved.getTitle(), saved.getStatus(), request.testCases().size());
    }

    @Override
    @Transactional
    public QuizSummaryResponse upsertSeedQuiz(UpsertQuizRequest request, PublishStatus status) {
        QuizEntity quiz = quizRepository.findBySlug(request.slug()).orElseGet(QuizEntity::new);
        applyQuizFields(quiz, request);
        quiz.setStatus(status);
        QuizEntity saved = quizRepository.save(quiz);
        saveQuizQuestions(saved.getId(), request.questions());
        return toQuizSummary(saved);
    }

    private void applyChallengeFields(CodingChallengeEntity challenge, UpsertChallengeRequest request) {
        challenge.setTopicId(request.topicId());
        challenge.setSlug(request.slug());
        challenge.setTitle(request.title().trim());
        challenge.setDescriptionMarkdown(request.descriptionMarkdown());
        challenge.setDifficulty(request.difficulty());
        challenge.setStarterCode(request.starterCode());
        challenge.setMethodSignature(request.methodSignature());
        challenge.setTimeLimitMs(request.timeLimitMs() != null ? request.timeLimitMs() : 3000);
        challenge.setMemoryLimitMb(request.memoryLimitMb() != null ? request.memoryLimitMb() : 256);
    }

    private void saveTestCases(UUID challengeId, List<TestCaseInput> inputs) {
        testCaseRepository.deleteByChallengeId(challengeId);
        testCaseRepository.flush();
        List<ChallengeTestCaseEntity> entities = inputs.stream()
                .map(in -> {
                    ChallengeTestCaseEntity tc = new ChallengeTestCaseEntity();
                    tc.setChallengeId(challengeId);
                    tc.setOrdinal(in.ordinal());
                    tc.setInputPayload(in.inputPayload());
                    tc.setExpectedOutput(in.expectedOutput());
                    tc.setHidden(in.isHidden());
                    tc.setExplanation(in.explanation());
                    return tc;
                })
                .toList();
        testCaseRepository.saveAll(entities);
    }

    private void applyQuizFields(QuizEntity quiz, UpsertQuizRequest request) {
        quiz.setTopicId(request.topicId());
        quiz.setSlug(request.slug());
        quiz.setTitle(request.title().trim());
        quiz.setDescription(request.description());
        quiz.setPassingScorePct(request.passingScorePct());
    }

    private void saveQuizQuestions(UUID quizId, List<QuizQuestionInput> inputs) {
        questionRepository.deleteByQuizId(quizId);
        questionRepository.flush();
        List<QuizQuestionEntity> entities = inputs.stream()
                .map(in -> {
                    QuizQuestionEntity q = new QuizQuestionEntity();
                    q.setQuizId(quizId);
                    q.setOrdinal(in.ordinal());
                    q.setQuestionMarkdown(in.questionMarkdown());
                    q.setOptionsJson(writeJson(in.options()));
                    q.setCorrectOptionId(in.correctOptionId());
                    q.setExplanationMarkdown(in.explanationMarkdown());
                    return q;
                })
                .toList();
        questionRepository.saveAll(entities);
    }

    private QuizSummaryResponse toQuizSummary(QuizEntity quiz) {
        return new QuizSummaryResponse(
                quiz.getId(), quiz.getSlug(), quiz.getTitle(), quiz.getPassingScorePct(), quiz.getStatus());
    }

    private List<QuizOption> parseOptions(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            return "{}";
        }
    }
}
