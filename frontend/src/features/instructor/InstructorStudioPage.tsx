import { useEffect, useState, type FormEvent } from 'react';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Input, Select, Textarea } from '@/shared/ui/FormControls';
import type {
  ChallengeDifficulty,
  CohortAnalyticsResponse,
  CourseDifficulty,
  CourseSummary,
  InstructorChallengeResponse,
  LessonDetailResponse,
  PagedResponse,
  PublishStatus,
  QuizSummaryResponse,
  TestCaseInput,
  TopicWithLessons,
} from '@/types/api';

type TabId = 'courses' | 'lessons' | 'challenges' | 'assessments' | 'cohort';

export function InstructorStudioPage() {
  const [tab, setTab] = useState<TabId>('courses');
  const [courses, setCourses] = useState<CourseSummary[]>([]);
  const [createdTopics, setCreatedTopics] = useState<TopicWithLessons[]>([]);
  const [createdLessons, setCreatedLessons] = useState<LessonDetailResponse[]>([]);
  const [createdChallenges, setCreatedChallenges] = useState<InstructorChallengeResponse[]>([]);
  const [createdQuizzes, setCreatedQuizzes] = useState<QuizSummaryResponse[]>([]);
  const [cohort, setCohort] = useState<CohortAnalyticsResponse | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Course form
  const [courseSlug, setCourseSlug] = useState('');
  const [courseTitle, setCourseTitle] = useState('');
  const [courseDescription, setCourseDescription] = useState('');
  const [courseDifficulty, setCourseDifficulty] = useState<CourseDifficulty>('BEGINNER');
  const [courseOrder, setCourseOrder] = useState('1');

  // Topic form
  const [topicCourseId, setTopicCourseId] = useState('');
  const [topicSlug, setTopicSlug] = useState('');
  const [topicTitle, setTopicTitle] = useState('');
  const [topicDesc, setTopicDesc] = useState('');
  const [topicOrder, setTopicOrder] = useState('1');

  // Lesson form
  const [lessonTopicId, setLessonTopicId] = useState('');
  const [lessonSlug, setLessonSlug] = useState('');
  const [lessonTitle, setLessonTitle] = useState('');
  const [lessonMarkdown, setLessonMarkdown] = useState('');
  const [lessonJavaCode, setLessonJavaCode] = useState('public class LessonExample {}');
  const [lessonAlgoSlug, setLessonAlgoSlug] = useState('');

  // Challenge form
  const [chalTopicId, setChalTopicId] = useState('');
  const [chalSlug, setChalSlug] = useState('');
  const [chalTitle, setChalTitle] = useState('');
  const [chalDesc, setChalDesc] = useState('');
  const [chalDifficulty, setChalDifficulty] = useState<ChallengeDifficulty>('EASY');
  const [chalStarter, setChalStarter] = useState('public class Solution {\n  \n}');
  const [chalSig, setChalSig] = useState('int solve(int[] nums)');
  const [chalTests, setChalTests] = useState<TestCaseInput[]>([
    {
      ordinal: 1,
      inputPayload: '1,2,3',
      expectedOutput: '6',
      isHidden: false,
      explanation: 'Sample',
    },
  ]);

  // Quiz form
  const [quizTopicId, setQuizTopicId] = useState('');
  const [quizSlug, setQuizSlug] = useState('');
  const [quizTitle, setQuizTitle] = useState('');
  const [quizPassPct, setQuizPassPct] = useState('70');
  const [quizQuestionText, setQuizQuestionText] = useState('');
  const [quizOptA, setQuizOptA] = useState('');
  const [quizOptB, setQuizOptB] = useState('');
  const [quizCorrect, setQuizCorrect] = useState('a');
  const [quizExplanation, setQuizExplanation] = useState('');

  useEffect(() => {
    let active = true;
    Promise.all([
      apiRequest<PagedResponse<CourseSummary>>('/api/v1/instructor/courses?page=0&size=20'),
      apiRequest<CohortAnalyticsResponse>('/api/v1/instructor/analytics/cohort'),
    ])
      .then(([coursePage, cohortData]) => {
        if (!active) {
          return;
        }
        setCourses(coursePage.items);
        if (coursePage.items.length > 0) {
          setTopicCourseId((prev) => prev || coursePage.items[0].id);
        }
        setCohort(cohortData);
      })
      .catch((err) => {
        if (!active) {
          return;
        }
        setError(
          err instanceof ApiClientError ? err.message : 'Unable to load instructor workspace.',
        );
      });
    return () => {
      active = false;
    };
  }, []);

  const clearMessages = () => {
    setNotice(null);
    setError(null);
  };

  const handleCreateCourse = async (e: FormEvent) => {
    e.preventDefault();
    clearMessages();
    try {
      const created = await apiRequest<CourseSummary>('/api/v1/instructor/courses', {
        method: 'POST',
        body: JSON.stringify({
          slug: courseSlug.trim(),
          title: courseTitle.trim(),
          description: courseDescription.trim(),
          difficulty: courseDifficulty,
          sortOrder: Number(courseOrder),
        }),
      });
      setCourses((prev) => [...prev, created]);
      setCourseSlug('');
      setCourseTitle('');
      setCourseDescription('');
      setNotice(`Draft course "${created.title}" created.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to create course.');
    }
  };

  const handleToggleCoursePublish = async (course: CourseSummary) => {
    clearMessages();
    const nextStatus: PublishStatus = course.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED';
    try {
      const updated = await apiRequest<CourseSummary>(
        `/api/v1/instructor/courses/${course.id}/publish`,
        {
          method: 'PATCH',
          body: JSON.stringify({ status: nextStatus }),
        },
      );
      setCourses((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
      setNotice(`Course "${updated.title}" set to ${updated.status}.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to update course status.');
    }
  };

  const handleCreateTopic = async (e: FormEvent) => {
    e.preventDefault();
    clearMessages();
    try {
      const created = await apiRequest<TopicWithLessons>('/api/v1/instructor/topics', {
        method: 'POST',
        body: JSON.stringify({
          courseId: topicCourseId,
          slug: topicSlug.trim(),
          title: topicTitle.trim(),
          description: topicDesc.trim(),
          sortOrder: Number(topicOrder),
          status: 'PUBLISHED',
        }),
      });
      setCreatedTopics((prev) => [...prev, created]);
      setLessonTopicId(created.id);
      setChalTopicId(created.id);
      setQuizTopicId(created.id);
      setTopicSlug('');
      setTopicTitle('');
      setTopicDesc('');
      setNotice(`Topic "${created.title}" created (${created.id}).`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to create topic.');
    }
  };

  const handleCreateLesson = async (e: FormEvent) => {
    e.preventDefault();
    clearMessages();
    try {
      const created = await apiRequest<LessonDetailResponse>('/api/v1/instructor/lessons', {
        method: 'POST',
        body: JSON.stringify({
          topicId: lessonTopicId.trim(),
          slug: lessonSlug.trim(),
          title: lessonTitle.trim(),
          contentMarkdown: lessonMarkdown,
          referenceJavaCode: lessonJavaCode,
          linkedAlgorithmSlug: lessonAlgoSlug.trim() || null,
          sortOrder: createdLessons.length + 1,
        }),
      });
      setCreatedLessons((prev) => [...prev, created]);
      setLessonSlug('');
      setLessonTitle('');
      setLessonMarkdown('');
      setNotice(`Draft lesson "${created.title}" created and indexed for RAG.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to create lesson.');
    }
  };

  const handlePublishLesson = async (lesson: LessonDetailResponse) => {
    clearMessages();
    const nextStatus: PublishStatus = lesson.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED';
    try {
      const updated = await apiRequest<LessonDetailResponse>(
        `/api/v1/instructor/lessons/${lesson.id}/publish`,
        {
          method: 'PATCH',
          body: JSON.stringify({ status: nextStatus }),
        },
      );
      setCreatedLessons((prev) => prev.map((l) => (l.id === updated.id ? updated : l)));
      setNotice(`Lesson "${updated.title}" set to ${updated.status}.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to update lesson status.');
    }
  };

  const handleCreateChallenge = async (e: FormEvent) => {
    e.preventDefault();
    clearMessages();
    try {
      const created = await apiRequest<InstructorChallengeResponse>(
        '/api/v1/instructor/challenges',
        {
          method: 'POST',
          body: JSON.stringify({
            topicId: chalTopicId.trim(),
            slug: chalSlug.trim(),
            title: chalTitle.trim(),
            descriptionMarkdown: chalDesc,
            difficulty: chalDifficulty,
            starterCode: chalStarter,
            methodSignature: chalSig.trim(),
            testCases: chalTests,
          }),
        },
      );
      setCreatedChallenges((prev) => [...prev, created]);
      setNotice(
        `Draft challenge "${created.title}" created with ${created.testCasesCount} test cases.`,
      );
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to create challenge.');
    }
  };

  const handlePublishChallenge = async (chal: InstructorChallengeResponse) => {
    clearMessages();
    const nextStatus: PublishStatus = chal.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED';
    try {
      const updated = await apiRequest<InstructorChallengeResponse>(
        `/api/v1/instructor/challenges/${chal.id}/publish`,
        {
          method: 'PATCH',
          body: JSON.stringify({ status: nextStatus }),
        },
      );
      setCreatedChallenges((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
      setNotice(`Challenge "${updated.title}" set to ${updated.status}.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to publish challenge.');
    }
  };

  const handleCreateAssessment = async (e: FormEvent) => {
    e.preventDefault();
    clearMessages();
    try {
      const created = await apiRequest<QuizSummaryResponse>('/api/v1/instructor/assessments', {
        method: 'POST',
        body: JSON.stringify({
          topicId: quizTopicId.trim(),
          slug: quizSlug.trim(),
          title: quizTitle.trim(),
          passingScorePct: Number(quizPassPct),
          questions: [
            {
              ordinal: 1,
              questionMarkdown: quizQuestionText.trim(),
              options: [
                { id: 'a', text: quizOptA.trim() },
                { id: 'b', text: quizOptB.trim() },
              ],
              correctOptionId: quizCorrect,
              explanationMarkdown: quizExplanation.trim(),
            },
          ],
        }),
      });
      setCreatedQuizzes((prev) => [...prev, created]);
      setNotice(`Draft quiz "${created.title}" created.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to create assessment.');
    }
  };

  const handlePublishQuiz = async (quiz: QuizSummaryResponse) => {
    clearMessages();
    const nextStatus: PublishStatus = quiz.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED';
    try {
      const updated = await apiRequest<QuizSummaryResponse>(
        `/api/v1/instructor/assessments/${quiz.id}/publish`,
        {
          method: 'PATCH',
          body: JSON.stringify({ status: nextStatus }),
        },
      );
      setCreatedQuizzes((prev) => prev.map((q) => (q.id === updated.id ? updated : q)));
      setNotice(`Assessment "${updated.title}" set to ${updated.status}.`);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to publish assessment.');
    }
  };

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Instructor Content Studio</h1>
        <p className="text-sm text-[var(--muted-foreground)]">
          Author courses, lessons, coding challenges, and MCQ assessments, then publish to students.
        </p>
      </div>

      <div className="flex flex-wrap gap-2" role="tablist" aria-label="Instructor Studio Tabs">
        {(
          [
            ['courses', 'Courses & Topics'],
            ['lessons', 'Lessons'],
            ['challenges', 'Challenges'],
            ['assessments', 'Assessments'],
            ['cohort', 'Cohort Analytics'],
          ] as const
        ).map(([id, label]) => (
          <Button
            key={id}
            size="sm"
            variant={tab === id ? 'primary' : 'outline'}
            onClick={() => setTab(id)}
          >
            {label}
          </Button>
        ))}
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}
      {notice ? <Alert variant="success">{notice}</Alert> : null}

      {tab === 'courses' ? (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>Course Catalog ({courses.length})</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3">
              {courses.map((course) => (
                <div
                  key={course.id}
                  className="flex flex-wrap items-center justify-between gap-2 rounded border border-[var(--border)] p-3"
                >
                  <div>
                    <p className="font-medium">{course.title}</p>
                    <p className="font-mono text-xs text-[var(--muted-foreground)]">
                      {course.slug}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge variant={course.status === 'PUBLISHED' ? 'success' : 'outline'}>
                      {course.status}
                    </Badge>
                    <Button
                      size="sm"
                      variant="secondary"
                      onClick={() => void handleToggleCoursePublish(course)}
                    >
                      {course.status === 'PUBLISHED' ? 'Unpublish' : 'Publish'}
                    </Button>
                  </div>
                </div>
              ))}
            </CardContent>
          </Card>

          <div className="space-y-6">
            <Card>
              <CardHeader>
                <CardTitle>Create Course</CardTitle>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleCreateCourse} className="space-y-3">
                  <Input
                    label="Course Slug"
                    value={courseSlug}
                    onChange={(e) => setCourseSlug(e.target.value)}
                    placeholder="graphs-101"
                    required
                  />
                  <Input
                    label="Course Title"
                    value={courseTitle}
                    onChange={(e) => setCourseTitle(e.target.value)}
                    placeholder="Graphs 101"
                    required
                  />
                  <Textarea
                    label="Course Description"
                    rows={2}
                    value={courseDescription}
                    onChange={(e) => setCourseDescription(e.target.value)}
                    required
                  />
                  <div className="grid grid-cols-2 gap-3">
                    <Select
                      label="Difficulty"
                      value={courseDifficulty}
                      onChange={(e) => setCourseDifficulty(e.target.value as CourseDifficulty)}
                    >
                      <option value="BEGINNER">BEGINNER</option>
                      <option value="INTERMEDIATE">INTERMEDIATE</option>
                      <option value="ADVANCED">ADVANCED</option>
                    </Select>
                    <Input
                      label="Sort Order"
                      type="number"
                      value={courseOrder}
                      onChange={(e) => setCourseOrder(e.target.value)}
                      required
                    />
                  </div>
                  <Button type="submit">Create Draft Course</Button>
                </form>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Create Topic</CardTitle>
              </CardHeader>
              <CardContent>
                <form onSubmit={handleCreateTopic} className="space-y-3">
                  <Select
                    label="Parent Course"
                    value={topicCourseId}
                    onChange={(e) => setTopicCourseId(e.target.value)}
                  >
                    {courses.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.title}
                      </option>
                    ))}
                  </Select>
                  <Input
                    label="Topic Slug"
                    value={topicSlug}
                    onChange={(e) => setTopicSlug(e.target.value)}
                    placeholder="graph-traversals"
                    required
                  />
                  <Input
                    label="Topic Title"
                    value={topicTitle}
                    onChange={(e) => setTopicTitle(e.target.value)}
                    required
                  />
                  <Textarea
                    label="Topic Description"
                    rows={2}
                    value={topicDesc}
                    onChange={(e) => setTopicDesc(e.target.value)}
                    required
                  />
                  <Input
                    label="Topic Sort Order"
                    type="number"
                    value={topicOrder}
                    onChange={(e) => setTopicOrder(e.target.value)}
                    required
                  />
                  <Button type="submit" variant="secondary">
                    Create Topic
                  </Button>
                </form>

                {createdTopics.length > 0 ? (
                  <div className="mt-3 space-y-1 text-xs text-[var(--muted-foreground)]">
                    {createdTopics.map((t) => (
                      <p key={t.id} className="font-mono">
                        Created Topic ID: {t.id} ({t.slug})
                      </p>
                    ))}
                  </div>
                ) : null}
              </CardContent>
            </Card>
          </div>
        </div>
      ) : null}

      {tab === 'lessons' ? (
        <Card>
          <CardHeader>
            <CardTitle>Author Lesson &amp; RAG Notes</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <form onSubmit={handleCreateLesson} className="space-y-3">
              <div className="grid gap-3 md:grid-cols-2">
                <Input
                  label="Topic UUID"
                  value={lessonTopicId}
                  onChange={(e) => setLessonTopicId(e.target.value)}
                  required
                />
                <Input
                  label="Linked Algorithm Slug (optional)"
                  value={lessonAlgoSlug}
                  onChange={(e) => setLessonAlgoSlug(e.target.value)}
                  placeholder="bubble-sort"
                />
                <Input
                  label="Lesson Slug"
                  value={lessonSlug}
                  onChange={(e) => setLessonSlug(e.target.value)}
                  required
                />
                <Input
                  label="Lesson Title"
                  value={lessonTitle}
                  onChange={(e) => setLessonTitle(e.target.value)}
                  required
                />
              </div>
              <Textarea
                label="Lesson Markdown"
                rows={4}
                value={lessonMarkdown}
                onChange={(e) => setLessonMarkdown(e.target.value)}
                required
              />
              <Textarea
                label="Reference Java 21 Code"
                rows={4}
                value={lessonJavaCode}
                onChange={(e) => setLessonJavaCode(e.target.value)}
                required
              />
              <Button type="submit">Create Draft Lesson</Button>
            </form>

            {createdLessons.map((l) => (
              <div
                key={l.id}
                className="flex items-center justify-between rounded border border-[var(--border)] p-3"
              >
                <span>{l.title}</span>
                <div className="flex items-center gap-2">
                  <Badge variant={l.status === 'PUBLISHED' ? 'success' : 'outline'}>
                    {l.status}
                  </Badge>
                  <Button size="sm" variant="secondary" onClick={() => void handlePublishLesson(l)}>
                    {l.status === 'PUBLISHED' ? 'Unpublish' : 'Publish'}
                  </Button>
                </div>
              </div>
            ))}
          </CardContent>
        </Card>
      ) : null}

      {tab === 'challenges' ? (
        <Card>
          <CardHeader>
            <CardTitle>Author Coding Challenge &amp; Test Cases</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <form onSubmit={handleCreateChallenge} className="space-y-3">
              <div className="grid gap-3 md:grid-cols-3">
                <Input
                  label="Topic UUID"
                  value={chalTopicId}
                  onChange={(e) => setChalTopicId(e.target.value)}
                  required
                />
                <Input
                  label="Challenge Slug"
                  value={chalSlug}
                  onChange={(e) => setChalSlug(e.target.value)}
                  required
                />
                <Input
                  label="Challenge Title"
                  value={chalTitle}
                  onChange={(e) => setChalTitle(e.target.value)}
                  required
                />
              </div>
              <div className="grid gap-3 md:grid-cols-2">
                <Select
                  label="Difficulty"
                  value={chalDifficulty}
                  onChange={(e) => setChalDifficulty(e.target.value as ChallengeDifficulty)}
                >
                  <option value="EASY">EASY</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HARD">HARD</option>
                </Select>
                <Input
                  label="Method Signature"
                  value={chalSig}
                  onChange={(e) => setChalSig(e.target.value)}
                  required
                />
              </div>
              <Textarea
                label="Problem Description Markdown"
                rows={3}
                value={chalDesc}
                onChange={(e) => setChalDesc(e.target.value)}
                required
              />
              <Textarea
                label="Starter Solution.java"
                rows={3}
                value={chalStarter}
                onChange={(e) => setChalStarter(e.target.value)}
                required
              />

              <div className="space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Test Cases</span>
                  <Button
                    size="sm"
                    variant="outline"
                    onClick={() =>
                      setChalTests((prev) => [
                        ...prev,
                        {
                          ordinal: prev.length + 1,
                          inputPayload: '',
                          expectedOutput: '',
                          isHidden: true,
                        },
                      ])
                    }
                  >
                    Add Test Case
                  </Button>
                </div>
                {chalTests.map((tc, idx) => (
                  <div
                    key={tc.ordinal}
                    className="grid items-end gap-2 rounded border border-[var(--border)] p-2.5 md:grid-cols-4"
                  >
                    <Input
                      label={`Input #${tc.ordinal}`}
                      value={tc.inputPayload}
                      onChange={(e) =>
                        setChalTests((prev) =>
                          prev.map((row, i) =>
                            i === idx ? { ...row, inputPayload: e.target.value } : row,
                          ),
                        )
                      }
                    />
                    <Input
                      label="Expected Output"
                      value={tc.expectedOutput}
                      onChange={(e) =>
                        setChalTests((prev) =>
                          prev.map((row, i) =>
                            i === idx ? { ...row, expectedOutput: e.target.value } : row,
                          ),
                        )
                      }
                    />
                    <label className="flex items-center gap-2 pb-2 text-xs">
                      <input
                        type="checkbox"
                        checked={tc.isHidden}
                        onChange={(e) =>
                          setChalTests((prev) =>
                            prev.map((row, i) =>
                              i === idx ? { ...row, isHidden: e.target.checked } : row,
                            ),
                          )
                        }
                      />
                      <span>Hidden Test</span>
                    </label>
                  </div>
                ))}
              </div>

              <Button type="submit">Create Draft Challenge</Button>
            </form>

            {createdChallenges.map((c) => (
              <div
                key={c.id}
                className="flex items-center justify-between rounded border border-[var(--border)] p-3"
              >
                <span>
                  {c.title} ({c.testCasesCount} tests)
                </span>
                <div className="flex items-center gap-2">
                  <Badge variant={c.status === 'PUBLISHED' ? 'success' : 'outline'}>
                    {c.status}
                  </Badge>
                  <Button
                    size="sm"
                    variant="secondary"
                    onClick={() => void handlePublishChallenge(c)}
                  >
                    {c.status === 'PUBLISHED' ? 'Unpublish' : 'Publish'}
                  </Button>
                </div>
              </div>
            ))}
          </CardContent>
        </Card>
      ) : null}

      {tab === 'assessments' ? (
        <Card>
          <CardHeader>
            <CardTitle>Author MCQ Assessment</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <form onSubmit={handleCreateAssessment} className="space-y-3">
              <div className="grid gap-3 md:grid-cols-3">
                <Input
                  label="Topic UUID"
                  value={quizTopicId}
                  onChange={(e) => setQuizTopicId(e.target.value)}
                  required
                />
                <Input
                  label="Quiz Slug"
                  value={quizSlug}
                  onChange={(e) => setQuizSlug(e.target.value)}
                  required
                />
                <Input
                  label="Quiz Title"
                  value={quizTitle}
                  onChange={(e) => setQuizTitle(e.target.value)}
                  required
                />
              </div>
              <Input
                label="Passing Score (%)"
                type="number"
                min={1}
                max={100}
                value={quizPassPct}
                onChange={(e) => setQuizPassPct(e.target.value)}
                required
              />
              <Textarea
                label="Question #1 Prompt"
                rows={2}
                value={quizQuestionText}
                onChange={(e) => setQuizQuestionText(e.target.value)}
                required
              />
              <div className="grid gap-3 md:grid-cols-3">
                <Input
                  label="Option A"
                  value={quizOptA}
                  onChange={(e) => setQuizOptA(e.target.value)}
                  required
                />
                <Input
                  label="Option B"
                  value={quizOptB}
                  onChange={(e) => setQuizOptB(e.target.value)}
                  required
                />
                <Select
                  label="Correct Option"
                  value={quizCorrect}
                  onChange={(e) => setQuizCorrect(e.target.value)}
                >
                  <option value="a">Option A</option>
                  <option value="b">Option B</option>
                </Select>
              </div>
              <Input
                label="Explanation"
                value={quizExplanation}
                onChange={(e) => setQuizExplanation(e.target.value)}
                required
              />
              <Button type="submit">Create Draft Assessment</Button>
            </form>

            {createdQuizzes.map((q) => (
              <div
                key={q.id}
                className="flex items-center justify-between rounded border border-[var(--border)] p-3"
              >
                <span>{q.title}</span>
                <div className="flex items-center gap-2">
                  <Badge variant={q.status === 'PUBLISHED' ? 'success' : 'outline'}>
                    {q.status}
                  </Badge>
                  <Button size="sm" variant="secondary" onClick={() => void handlePublishQuiz(q)}>
                    {q.status === 'PUBLISHED' ? 'Unpublish' : 'Publish'}
                  </Button>
                </div>
              </div>
            ))}
          </CardContent>
        </Card>
      ) : null}

      {tab === 'cohort' ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Card>
            <CardHeader>
              <CardTitle>Total Students</CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold tabular-nums">{cohort?.totalStudents ?? 0}</p>
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>Avg Lesson Completion</CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold tabular-nums">
                {cohort?.averageLessonCompletionPct ?? 0}%
              </p>
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>Challenge Acceptance</CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold tabular-nums">
                {cohort?.challengeAcceptanceRatePct ?? 0}%
              </p>
            </CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>Average Quiz Score</CardTitle>
            </CardHeader>
            <CardContent>
              <p className="text-2xl font-bold tabular-nums">{cohort?.averageQuizScorePct ?? 0}%</p>
            </CardContent>
          </Card>
        </div>
      ) : null}
    </div>
  );
}
