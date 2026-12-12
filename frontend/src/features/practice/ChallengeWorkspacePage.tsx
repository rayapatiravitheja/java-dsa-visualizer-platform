import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Bot, Play, Save } from 'lucide-react';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { MonacoJavaEditor } from '@/features/sandbox/MonacoJavaEditor';
import { ApiClientError, apiRequest, watchExecutionJob } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { MarkdownView } from '@/shared/ui/MarkdownView';
import type {
  ChallengeDetailResponse,
  ChallengeSubmissionItem,
  CodeDraftResponse,
  ExecutionJobResponse,
  PagedResponse,
  SubmissionAcceptedResponse,
} from '@/types/api';

export function ChallengeWorkspacePage() {
  const { slug } = useParams<{ slug: string }>();
  const { openTutor } = useAiTutor();

  const [challenge, setChallenge] = useState<ChallengeDetailResponse | null>(null);
  const [submissions, setSubmissions] = useState<ChallengeSubmissionItem[]>([]);
  const [sourceCode, setSourceCode] = useState('');
  const [leftTab, setLeftTab] = useState<'problem' | 'submissions'>('problem');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [job, setJob] = useState<ExecutionJobResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const abortRef = useRef<AbortController | null>(null);

  const loadSubmissions = useCallback(async (challengeSlug: string) => {
    try {
      const subPage = await apiRequest<PagedResponse<ChallengeSubmissionItem>>(
        `/api/v1/challenges/${challengeSlug}/submissions?page=0&size=10`,
      );
      setSubmissions(subPage.items);
    } catch {
      // Non-fatal
    }
  }, []);

  useEffect(() => {
    if (!slug) {
      return;
    }
    let active = true;
    Promise.all([
      apiRequest<ChallengeDetailResponse>(`/api/v1/challenges/${slug}`),
      apiRequest<PagedResponse<ChallengeSubmissionItem>>(
        `/api/v1/challenges/${slug}/submissions?page=0&size=10`,
      ).catch(() => ({
        page: 0,
        size: 10,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        items: [],
      })),
    ])
      .then(async ([detail, subPage]) => {
        if (!active) {
          return;
        }
        setChallenge(detail);
        setSubmissions(subPage.items);
        let initialCode = detail.starterCode;
        try {
          const draft = await apiRequest<CodeDraftResponse>(
            `/api/v1/drafts?contextType=CHALLENGE&challengeId=${detail.id}`,
          );
          if (draft.sourceCode && draft.sourceCode.trim().length > 0) {
            initialCode = draft.sourceCode;
          }
        } catch {
          // Use starterCode when no saved draft
        }
        if (active) {
          setSourceCode(initialCode);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load challenge.');
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
      abortRef.current?.abort();
    };
  }, [slug]);

  const handleSaveDraft = async () => {
    if (!challenge) {
      return;
    }
    setNotice(null);
    setError(null);
    try {
      await apiRequest<CodeDraftResponse>('/api/v1/drafts', {
        method: 'PUT',
        body: JSON.stringify({
          contextType: 'CHALLENGE',
          challengeId: challenge.id,
          sourceCode,
        }),
      });
      setNotice('Challenge draft saved.');
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Could not save draft.');
    }
  };

  const handleSubmit = async () => {
    if (!slug || !challenge) {
      return;
    }
    setError(null);
    setNotice(null);
    if (!sourceCode.trim()) {
      setError('Solution code cannot be blank.');
      return;
    }

    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;
    setSubmitting(true);

    try {
      const accepted = await apiRequest<SubmissionAcceptedResponse>(
        `/api/v1/challenges/${slug}/submit`,
        {
          method: 'POST',
          body: JSON.stringify({ sourceCode }),
        },
      );
      setJob({
        jobId: accepted.jobId,
        jobType: 'CHALLENGE',
        status: 'QUEUED',
        stdout: null,
        stderr: null,
        compileError: null,
        exitCode: null,
        executionTimeMs: null,
        verdictSummary: null,
        createdAt: new Date().toISOString(),
        completedAt: null,
      });

      await watchExecutionJob(
        accepted.jobId,
        (snapshot) => {
          setJob(snapshot);
        },
        controller.signal,
      );
      await loadSubmissions(slug);
    } catch (err) {
      if ((err as Error).name !== 'AbortError') {
        setError(err instanceof ApiClientError ? err.message : 'Submission failed.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <div className="h-64 animate-pulse rounded-lg bg-[var(--muted)]" />;
  }

  if (!challenge) {
    return (
      <div className="mx-auto max-w-4xl space-y-4">
        <Link to="/challenges">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" /> Back to Challenges
          </Button>
        </Link>
        <Alert variant="destructive">{error ?? 'Challenge not found.'}</Alert>
      </div>
    );
  }

  const passedTests =
    typeof job?.verdictSummary?.passedTests === 'number' ? job.verdictSummary.passedTests : null;
  const totalTests =
    typeof job?.verdictSummary?.totalTests === 'number' ? job.verdictSummary.totalTests : null;

  return (
    <div className="mx-auto max-w-7xl space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <Link to="/challenges">
            <Button variant="ghost" size="sm">
              <ArrowLeft className="h-4 w-4" aria-hidden="true" />
              <span>Challenges</span>
            </Button>
          </Link>
          <h1 className="text-xl font-bold tracking-tight">{challenge.title}</h1>
          <Badge variant="outline">{challenge.difficulty}</Badge>
        </div>

        <div className="flex flex-wrap gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() =>
              openTutor({
                mode: 'HINT',
                challengeId: challenge.id,
                codeSnippet: sourceCode,
                errorMessage: job?.compileError ?? job?.stderr ?? null,
                contextLabel: `Challenge: ${challenge.title}`,
              })
            }
          >
            <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
            <span>Ask AI Hint</span>
          </Button>
          <Button variant="secondary" size="sm" onClick={handleSaveDraft}>
            <Save className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Save Draft</span>
          </Button>
          <Button size="sm" loading={submitting} onClick={handleSubmit}>
            <Play className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Submit Solution</span>
          </Button>
        </div>
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}
      {notice ? <Alert variant="success">{notice}</Alert> : null}

      <div className="grid gap-4 lg:grid-cols-12">
        <Card className="lg:col-span-5">
          <CardHeader>
            <div className="flex gap-2" role="tablist">
              <Button
                size="sm"
                variant={leftTab === 'problem' ? 'primary' : 'outline'}
                onClick={() => setLeftTab('problem')}
              >
                Problem
              </Button>
              <Button
                size="sm"
                variant={leftTab === 'submissions' ? 'primary' : 'outline'}
                onClick={() => setLeftTab('submissions')}
              >
                Submissions ({submissions.length})
              </Button>
            </div>
          </CardHeader>
          <CardContent>
            {leftTab === 'problem' ? (
              <div className="space-y-4">
                <div className="rounded bg-[var(--muted)] px-3 py-1.5 font-mono text-xs">
                  {challenge.methodSignature}
                </div>
                <MarkdownView content={challenge.descriptionMarkdown} />

                <div className="space-y-2 border-t border-[var(--border)] pt-3">
                  <h2 className="text-sm font-semibold">Public Sample Tests</h2>
                  {challenge.publicTestCases.map((tc) => (
                    <div
                      key={tc.ordinal}
                      className="space-y-1 rounded border border-[var(--border)] p-2.5 text-xs"
                    >
                      <p className="font-semibold">Case {tc.ordinal}</p>
                      <p className="font-mono">
                        Input: <span>{tc.inputPayload}</span>
                      </p>
                      <p className="font-mono">
                        Expected: <span>{tc.expectedOutput}</span>
                      </p>
                      {tc.explanation ? (
                        <p className="text-[var(--muted-foreground)]">{tc.explanation}</p>
                      ) : null}
                    </div>
                  ))}
                </div>
              </div>
            ) : submissions.length === 0 ? (
              <p className="text-sm text-[var(--muted-foreground)]">No submissions yet.</p>
            ) : (
              <div className="space-y-2">
                {submissions.map((sub) => (
                  <div
                    key={sub.id}
                    className="flex items-center justify-between rounded border border-[var(--border)] px-3 py-2 text-xs"
                  >
                    <Badge variant={sub.verdict === 'ACCEPTED' ? 'success' : 'warning'}>
                      {sub.verdict}
                    </Badge>
                    <span className="tabular-nums">
                      {sub.passedTests} / {sub.totalTests} tests
                    </span>
                    <span className="text-[var(--muted-foreground)] tabular-nums">
                      {new Date(sub.submittedAt).toLocaleString()}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <div className="space-y-4 lg:col-span-7">
          <MonacoJavaEditor
            label="Solution.java"
            value={sourceCode}
            onChange={setSourceCode}
            compileError={job?.compileError}
            height="360px"
          />

          <Card>
            <CardHeader>
              <CardTitle>Grading Verdict</CardTitle>
              {job ? (
                <Badge variant={job.status === 'COMPLETED' ? 'success' : 'warning'}>
                  {job.status}
                </Badge>
              ) : null}
            </CardHeader>
            <CardContent className="space-y-2 text-sm">
              {!job ? (
                <p className="text-[var(--muted-foreground)]">
                  Submit your Java solution to evaluate against public and hidden tests.
                </p>
              ) : (
                <>
                  {passedTests !== null && totalTests !== null ? (
                    <p className="font-semibold tabular-nums">
                      {passedTests} / {totalTests} tests passed
                    </p>
                  ) : null}
                  {job.compileError ? (
                    <pre className="overflow-x-auto rounded bg-red-950/10 p-2.5 font-mono text-xs text-[var(--destructive)]">
                      {job.compileError}
                    </pre>
                  ) : null}
                  {job.stderr ? (
                    <pre className="overflow-x-auto rounded bg-red-950/10 p-2.5 font-mono text-xs text-[var(--destructive)]">
                      {job.stderr}
                    </pre>
                  ) : null}
                </>
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
