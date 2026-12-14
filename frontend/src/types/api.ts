export type UserRole = 'STUDENT' | 'INSTRUCTOR' | 'ADMIN';
export type PublishStatus = 'DRAFT' | 'PUBLISHED';
export type PriorityTier = 'P0' | 'P1' | 'P2';
export type ThemePreference = 'LIGHT' | 'DARK' | 'SYSTEM';
export type CourseDifficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type ChallengeDifficulty = 'EASY' | 'MEDIUM' | 'HARD';
export type AlgorithmCategory =
  | 'ARRAYS_TECHNIQUES'
  | 'SORTING'
  | 'STRINGS'
  | 'LINKED_LIST'
  | 'STACK_QUEUE'
  | 'TREE'
  | 'GRAPH'
  | 'DYNAMIC_PROGRAMMING'
  | 'GREEDY'
  | 'BACKTRACKING'
  | 'BIT_MANIPULATION'
  | 'MATHEMATICAL'
  | 'COMPUTATIONAL_GEOMETRY'
  | 'CONCURRENCY_ADVANCED'
  | 'SEARCHING'
  | 'LINEAR_DS';
export type ExecutionJobType = 'FREEFORM' | 'CHALLENGE';
export type DraftContextType = 'SANDBOX' | 'CHALLENGE';
export type ExecutionStatus =
  | 'QUEUED'
  | 'COMPILING'
  | 'RUNNING'
  | 'COMPLETED'
  | 'COMPILE_ERROR'
  | 'WRONG_ANSWER'
  | 'RUNTIME_ERROR'
  | 'TIMEOUT'
  | 'SECURITY_VIOLATION';
export type SubmissionVerdict =
  | 'PENDING'
  | 'ACCEPTED'
  | 'WRONG_ANSWER'
  | 'COMPILE_ERROR'
  | 'RUNTIME_ERROR'
  | 'TIMEOUT'
  | 'SECURITY_VIOLATION';
export type AiTutorMode =
  'EXPLAIN_CODE' | 'EXPLAIN_ALGORITHM' | 'HINT' | 'DEBUG_ERROR' | 'GENERATE_PRACTICE_QUESTION';
export type AiProviderUsed = 'GEMINI' | 'CACHE' | 'FALLBACK';
export type TraceOperationType =
  | 'COMPARE'
  | 'SWAP'
  | 'ASSIGN'
  | 'HIGHLIGHT'
  | 'VISIT'
  | 'ENQUEUE'
  | 'DEQUEUE'
  | 'ROTATE'
  | 'FOUND'
  | 'NOT_FOUND'
  | 'DONE';
export type DsOperation =
  | 'PUSH'
  | 'POP'
  | 'ENQUEUE'
  | 'DEQUEUE'
  | 'INSERT_HEAD'
  | 'INSERT_TAIL'
  | 'DELETE_VALUE'
  | 'INSERT_NODE'
  | 'EXTRACT_ROOT'
  | 'SEARCH';

export interface FieldErrorItem {
  field: string;
  reason: string;
}

export interface ErrorResponse {
  code: string;
  message: string;
  timestamp: string;
  correlationId: string;
  path: string;
  fieldErrors?: FieldErrorItem[];
}

export interface PagedResponse<T> {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  items: T[];
}

export interface HealthStatusResponse {
  status: 'UP' | 'DEGRADED';
  timestamp: string;
}

export interface PublicCourseSummary {
  slug: string;
  title: string;
  description: string;
  difficulty: CourseDifficulty;
  topicCount: number;
  lessonCount: number;
}

export interface PublicShowcaseResponse {
  totalAlgorithms: number;
  liveTraceCount: number;
  categoryCount: number;
  courseCount: number;
  lessonCount: number;
  challengeCount: number;
  ragDocumentCount: number;
  featuredSlugs: string[];
  algorithms: AlgorithmSummary[];
  courses: PublicCourseSummary[];
}

export interface PublicTracePreviewRequest {
  slug: string;
  arrayInput?: number[] | null;
  targetValue?: number | null;
  textInput?: string | null;
  patternInput?: string | null;
  valuesInput?: number[] | null;
}

export interface UserProfile {
  id: string;
  email: string;
  username: string;
  displayName: string;
  bio: string | null;
  role: UserRole;
  active: boolean;
  themePreference: ThemePreference;
  dailyGoalMinutes: number;
  leaderboardOptIn: boolean;
  createdAt: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface RegisterRequest {
  email: string;
  username: string;
  displayName: string;
  password: string;
}

export interface LoginRequest {
  identifier: string;
  password: string;
}

export interface UpdateProfileRequest {
  displayName?: string;
  bio?: string;
  themePreference?: ThemePreference;
  dailyGoalMinutes?: number;
  leaderboardOptIn?: boolean;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface CourseSummary {
  id: string;
  slug: string;
  title: string;
  description: string;
  difficulty: CourseDifficulty;
  sortOrder: number;
  status: PublishStatus;
  topicCount: number;
  lessonCount: number;
  completedLessonCount: number;
}

export interface LessonSummary {
  id: string;
  slug: string;
  title: string;
  sortOrder: number;
  linkedAlgorithmSlug: string | null;
  completed: boolean;
}

export interface TopicWithLessons {
  id: string;
  slug: string;
  title: string;
  description: string;
  sortOrder: number;
  lessons: LessonSummary[];
}

export interface CourseDetailResponse {
  course: CourseSummary;
  topics: TopicWithLessons[];
}

export interface LessonDetailResponse {
  id: string;
  topicId: string;
  slug: string;
  title: string;
  contentMarkdown: string;
  timeComplexity: string | null;
  spaceComplexity: string | null;
  referenceJavaCode: string;
  linkedAlgorithmSlug: string | null;
  status: PublishStatus;
  completed: boolean;
}

export interface LessonCompletionResponse {
  lessonId: string;
  completed: boolean;
  completedAt: string;
}

export interface AlgorithmSummary {
  slug: string;
  name: string;
  category: AlgorithmCategory;
  subCategory: string | null;
  priorityTier: PriorityTier;
  timeComplexity: string;
  spaceComplexity: string;
  isDsLab: boolean;
  traceSupported: boolean;
  stable: boolean | null;
  displayOrder: number;
}

export interface AlgorithmDetailResponse {
  slug: string;
  name: string;
  category: AlgorithmCategory;
  subCategory: string | null;
  priorityTier: PriorityTier;
  description: string;
  timeComplexity: string;
  spaceComplexity: string;
  referenceJavaCode: string;
  defaultInput: Record<string, unknown>;
  maxInputSize: number;
  isDsLab: boolean;
  traceSupported: boolean;
  stable: boolean | null;
  javaNote: string | null;
  displayOrder: number;
}

export interface TraceMetrics {
  comparisons: number;
  swaps: number;
  steps: number;
}

export interface TraceStep {
  stepIndex: number;
  operationType: TraceOperationType;
  activeLine: number;
  stateSnapshot: Record<string, unknown>;
  variables: Record<string, unknown>;
  explanation: string;
  metrics: TraceMetrics;
}

export interface TraceResponse {
  algorithmSlug: string;
  referenceJavaCode: string;
  totalSteps: number;
  steps: TraceStep[];
}

export interface TraceRequest {
  arrayInput?: number[] | null;
  targetValue?: number | null;
  graphInput?: Record<string, unknown> | null;
  textInput?: string | null;
  patternInput?: string | null;
  valuesInput?: number[] | null;
}

export interface DsLabOperationRequest {
  operation: DsOperation;
  value?: number | null;
  currentState?: Record<string, unknown>;
}

export interface ExecutionAcceptedResponse {
  jobId: string;
  status: ExecutionStatus;
  sseUrl: string;
  pollUrl: string;
}

export interface ExecutionJobResponse {
  jobId: string;
  jobType: ExecutionJobType;
  status: ExecutionStatus;
  stdout: string | null;
  stderr: string | null;
  compileError: string | null;
  exitCode: number | null;
  executionTimeMs: number | null;
  verdictSummary: Record<string, unknown> | null;
  createdAt: string;
  completedAt: string | null;
}

export interface CodeDraftResponse {
  contextType: DraftContextType;
  challengeId: string | null;
  sourceCode: string;
  stdinPayload: string | null;
  updatedAt: string | null;
}

export interface UpsertCodeDraftRequest {
  contextType: DraftContextType;
  challengeId?: string | null;
  sourceCode: string;
  stdinPayload?: string | null;
}

export interface ChallengeSummary {
  id: string;
  slug: string;
  title: string;
  difficulty: ChallengeDifficulty;
  topicSlug: string;
  solved: boolean;
}

export interface PublicTestCase {
  ordinal: number;
  inputPayload: string;
  expectedOutput: string;
  explanation: string | null;
}

export interface ChallengeDetailResponse {
  id: string;
  slug: string;
  title: string;
  descriptionMarkdown: string;
  difficulty: ChallengeDifficulty;
  starterCode: string;
  methodSignature: string;
  timeLimitMs: number;
  memoryLimitMb: number;
  publicTestCases: PublicTestCase[];
}

export interface SubmissionAcceptedResponse {
  submissionId: string;
  jobId: string;
  verdict: SubmissionVerdict;
}

export interface ChallengeSubmissionItem {
  id: string;
  executionJobId: string;
  verdict: SubmissionVerdict;
  passedTests: number;
  totalTests: number;
  executionTimeMs: number | null;
  submittedAt: string;
}

export interface QuizOption {
  id: string;
  text: string;
}

export interface QuizQuestionView {
  id: string;
  ordinal: number;
  questionMarkdown: string;
  options: QuizOption[];
}

export interface QuizDetailResponse {
  id: string;
  slug: string;
  title: string;
  description: string | null;
  passingScorePct: number;
  questions: QuizQuestionView[];
}

export interface QuizQuestionFeedback {
  questionId: string;
  selectedOptionId: string;
  correctOptionId: string;
  isCorrect: boolean;
  explanationMarkdown: string;
}

export interface QuizAttemptResultResponse {
  attemptId: string;
  scorePct: number;
  correctCount: number;
  totalQuestions: number;
  passed: boolean;
  submittedAt: string;
  feedback: QuizQuestionFeedback[];
}

export interface QuizSummaryResponse {
  id: string;
  slug: string;
  title: string;
  passingScorePct: number;
  status: PublishStatus;
}

export interface AiTutorAskRequest {
  mode: AiTutorMode;
  prompt: string;
  lessonId?: string | null;
  challengeId?: string | null;
  algorithmSlug?: string | null;
  codeSnippet?: string | null;
  errorMessage?: string | null;
}

export interface AiTutorResponse {
  answerMarkdown: string;
  providerUsed: AiProviderUsed;
  fallbackUsed: boolean;
  referencedSources: string[];
  remainingUserDailyQuota: number;
}

export interface AiQuotaStatusResponse {
  dailyLimit: number;
  usedToday: number;
  remainingToday: number;
  aiEnabled: boolean;
  resetsAt: string;
}

export interface RecentActivityItem {
  type: string;
  title: string;
  timestamp: string;
}

export interface StudentProgressSummaryResponse {
  completedLessons: number;
  totalLessons: number;
  solvedChallenges: number;
  totalChallenges: number;
  recentActivities: RecentActivityItem[];
}

export interface TopicMasteryItem {
  topicSlug: string;
  topicTitle: string;
  masteryPct: number;
  lessonsPct: number;
  challengesPct: number;
  quizBestPct: number | null;
}

export interface TopicRecommendation {
  topicSlug: string;
  topicTitle: string;
  reason: string;
  currentMasteryPct: number;
}

export interface EarnedBadgeDto {
  code: string;
  name: string;
  description: string;
  awardedAt: string;
}

export interface GamificationProfileResponse {
  totalXp: number;
  currentStreakDays: number;
  longestStreakDays: number;
  badges: EarnedBadgeDto[];
}

export interface LeaderboardEntry {
  rank: number;
  displayName: string;
  totalXp: number;
  currentStreakDays: number;
}

export interface CohortAnalyticsResponse {
  totalStudents: number;
  averageLessonCompletionPct: number;
  challengeAcceptanceRatePct: number;
  averageQuizScorePct: number;
}

export interface InstructorChallengeResponse {
  id: string;
  slug: string;
  title: string;
  status: PublishStatus;
  testCasesCount: number;
}

export interface UpsertCourseRequest {
  slug: string;
  title: string;
  description: string;
  difficulty: CourseDifficulty;
  sortOrder: number;
}

export interface UpsertTopicRequest {
  courseId: string;
  slug: string;
  title: string;
  description: string;
  sortOrder: number;
  status?: PublishStatus;
}

export interface UpsertLessonRequest {
  topicId: string;
  slug: string;
  title: string;
  contentMarkdown: string;
  timeComplexity?: string | null;
  spaceComplexity?: string | null;
  referenceJavaCode: string;
  linkedAlgorithmSlug?: string | null;
  sortOrder: number;
}

export interface TestCaseInput {
  ordinal: number;
  inputPayload: string;
  expectedOutput: string;
  isHidden: boolean;
  explanation?: string | null;
}

export interface UpsertChallengeRequest {
  topicId: string;
  slug: string;
  title: string;
  descriptionMarkdown: string;
  difficulty: ChallengeDifficulty;
  starterCode: string;
  methodSignature: string;
  timeLimitMs?: number;
  memoryLimitMb?: number;
  testCases: TestCaseInput[];
}

export interface QuizQuestionInput {
  ordinal: number;
  questionMarkdown: string;
  options: QuizOption[];
  correctOptionId: string;
  explanationMarkdown: string;
}

export interface UpsertQuizRequest {
  topicId: string;
  slug: string;
  title: string;
  description?: string | null;
  passingScorePct: number;
  questions: QuizQuestionInput[];
}

export interface AiQuotaConfigDto {
  dailyUserLimit: number;
  dailyGlobalLimit: number;
  maxPromptChars: number;
  cacheTtlSeconds: number;
  aiEnabled: boolean;
}

export interface SystemTelemetryResponse {
  apiStatus: string;
  postgresStatus: string;
  redisStatus: string;
  sandboxQueueDepth: number;
  aiCallsToday: number;
  aiFallbackCountToday: number;
}

export interface AuditLogItem {
  id: string;
  actorUserId: string | null;
  action: string;
  targetType: string;
  targetId: string;
  detailsJson: Record<string, unknown>;
  createdAt: string;
}
