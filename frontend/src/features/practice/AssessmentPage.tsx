import { useEffect, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, XCircle } from 'lucide-react';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import type { PagedResponse, QuizAttemptResultResponse, QuizDetailResponse } from '@/types/api';

export function AssessmentPage() {
  const { slug } = useParams<{ slug: string }>();
  const [quiz, setQuiz] = useState<QuizDetailResponse | null>(null);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [result, setResult] = useState<QuizAttemptResultResponse | null>(null);
  const [attempts, setAttempts] = useState<QuizAttemptResultResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!slug) {
      return;
    }
    let active = true;
    Promise.all([
      apiRequest<QuizDetailResponse>(`/api/v1/assessments/${slug}`),
      apiRequest<PagedResponse<QuizAttemptResultResponse>>(
        `/api/v1/assessments/${slug}/attempts?page=0&size=10`,
      ).catch(() => ({
        page: 0,
        size: 10,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        items: [],
      })),
    ])
      .then(([quizData, attemptPage]) => {
        if (!active) {
          return;
        }
        setQuiz(quizData);
        setAttempts(attemptPage.items);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load assessment.');
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [slug]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!quiz || !slug) {
      return;
    }
    setError(null);
    const unanswered = quiz.questions.filter((q) => !answers[q.id]);
    if (unanswered.length > 0) {
      setError(`Please answer all questions (${unanswered.length} remaining).`);
      return;
    }
    setSubmitting(true);
    try {
      const graded = await apiRequest<QuizAttemptResultResponse>(
        `/api/v1/assessments/${slug}/submit`,
        {
          method: 'POST',
          body: JSON.stringify({ answers }),
        },
      );
      setResult(graded);
      setAttempts((prev) => [graded, ...prev]);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to grade quiz.');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <div className="h-56 animate-pulse rounded-lg bg-[var(--muted)]" />;
  }

  if (!quiz) {
    return (
      <div className="mx-auto max-w-4xl space-y-4">
        <Link to="/courses">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" /> Back to Courses
          </Button>
        </Link>
        <Alert variant="destructive">{error ?? 'Assessment not found.'}</Alert>
      </div>
    );
  }

  const answeredCount = quiz.questions.filter((q) => Boolean(answers[q.id])).length;
  const pct = quiz.questions.length > 0 ? (answeredCount / quiz.questions.length) * 100 : 0;

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div className="flex items-center justify-between">
        <Link to="/courses">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            <span>Back to Courses</span>
          </Button>
        </Link>
        <Badge variant="outline">Pass threshold: {quiz.passingScorePct}%</Badge>
      </div>

      <Card>
        <CardHeader>
          <div>
            <h1 className="text-2xl font-bold tracking-tight">{quiz.title}</h1>
            {quiz.description ? <CardDescription>{quiz.description}</CardDescription> : null}
          </div>
        </CardHeader>
        <CardContent>
          <ProgressBar
            value={pct}
            label={`${answeredCount} of ${quiz.questions.length} questions answered`}
          />
        </CardContent>
      </Card>

      {error ? <Alert variant="destructive">{error}</Alert> : null}

      {result ? (
        <Alert variant={result.passed ? 'success' : 'warning'} title={`Score: ${result.scorePct}%`}>
          {result.correctCount} of {result.totalQuestions} correct —{' '}
          {result.passed ? 'Passed!' : 'Review the explanations below and try again.'}
        </Alert>
      ) : null}

      <form onSubmit={handleSubmit} className="space-y-4">
        {quiz.questions.map((q) => {
          const fb = result?.feedback.find((f) => f.questionId === q.id);
          return (
            <Card key={q.id}>
              <CardHeader>
                <CardTitle>
                  Q{q.ordinal}. {q.questionMarkdown}
                </CardTitle>
                {fb ? (
                  fb.isCorrect ? (
                    <Badge variant="success">
                      <CheckCircle2 className="h-3.5 w-3.5" /> Correct
                    </Badge>
                  ) : (
                    <Badge variant="destructive">
                      <XCircle className="h-3.5 w-3.5" /> Incorrect
                    </Badge>
                  )
                ) : null}
              </CardHeader>
              <CardContent className="space-y-2">
                {q.options.map((opt) => (
                  <label
                    key={opt.id}
                    className="flex cursor-pointer items-center gap-3 rounded-md border border-[var(--border)] px-3 py-2 text-sm hover:bg-[var(--muted)]"
                  >
                    <input
                      type="radio"
                      name={`question-${q.id}`}
                      value={opt.id}
                      checked={answers[q.id] === opt.id}
                      onChange={() => setAnswers((prev) => ({ ...prev, [q.id]: opt.id }))}
                    />
                    <span>{opt.text}</span>
                  </label>
                ))}
                {fb ? (
                  <p className="mt-2 rounded bg-[var(--muted)] p-2.5 text-xs text-[var(--foreground)]">
                    <strong>Explanation:</strong> {fb.explanationMarkdown}
                  </p>
                ) : null}
              </CardContent>
            </Card>
          );
        })}

        <Button type="submit" loading={submitting}>
          Submit Assessment
        </Button>
      </form>

      {attempts.length > 0 ? (
        <Card>
          <CardHeader>
            <CardTitle>Previous Attempts</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2 text-xs">
            {attempts.map((a) => (
              <div
                key={a.attemptId}
                className="flex items-center justify-between rounded border border-[var(--border)] px-3 py-2"
              >
                <Badge variant={a.passed ? 'success' : 'warning'}>
                  {a.passed ? 'PASSED' : 'RETRY'}
                </Badge>
                <span className="font-semibold tabular-nums">
                  {a.scorePct}% ({a.correctCount}/{a.totalQuestions})
                </span>
                <span className="text-[var(--muted-foreground)] tabular-nums">
                  {new Date(a.submittedAt).toLocaleString()}
                </span>
              </div>
            ))}
          </CardContent>
        </Card>
      ) : null}
    </div>
  );
}
