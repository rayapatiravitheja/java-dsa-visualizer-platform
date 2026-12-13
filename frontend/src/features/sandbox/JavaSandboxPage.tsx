import { useEffect, useRef, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { Bot, Play, RotateCcw, Save } from 'lucide-react';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { MonacoJavaEditor } from '@/features/sandbox/MonacoJavaEditor';
import { ApiClientError, apiRequest, watchExecutionJob } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Textarea } from '@/shared/ui/FormControls';
import type {
  CodeDraftResponse,
  ExecutionAcceptedResponse,
  ExecutionJobResponse,
  ExecutionStatus,
} from '@/types/api';

const DEFAULT_MAIN_JAVA = `import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("Hello AlgoViz Java 21!");
        if (sc.hasNextLine()) {
            System.out.println("Stdin: " + sc.nextLine());
        }
    }
}
`;

const MAX_SOURCE_BYTES = 65536;
const MAX_STDIN_BYTES = 32768;

function verdictVariant(
  status: ExecutionStatus,
): 'success' | 'warning' | 'destructive' | 'primary' {
  if (status === 'COMPLETED') {
    return 'success';
  }
  if (status === 'QUEUED' || status === 'COMPILING' || status === 'RUNNING') {
    return 'primary';
  }
  if (status === 'WRONG_ANSWER') {
    return 'warning';
  }
  return 'destructive';
}

interface SandboxLocationState {
  sourceCode?: string;
}

export function JavaSandboxPage() {
  const { openTutor } = useAiTutor();
  const location = useLocation();
  const locationState = location.state as SandboxLocationState | null;
  const passedSourceCode =
    typeof locationState?.sourceCode === 'string' && locationState.sourceCode.trim().length > 0
      ? locationState.sourceCode
      : null;

  const [sourceState, setSourceState] = useState<{
    locationKey: string;
    code: string;
  }>(() => ({
    locationKey: location.key,
    code: passedSourceCode ?? DEFAULT_MAIN_JAVA,
  }));

  const sourceCode =
    location.key !== sourceState.locationKey && passedSourceCode
      ? passedSourceCode
      : sourceState.code;

  const setSourceCode = (nextCode: string) => {
    setSourceState({ locationKey: location.key, code: nextCode });
  };

  const [stdinPayload, setStdinPayload] = useState('');
  const [savingDraft, setSavingDraft] = useState(false);
  const [draftNotice, setDraftNotice] = useState<string | null>(null);
  const [running, setRunning] = useState(false);
  const [job, setJob] = useState<ExecutionJobResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const abortRef = useRef<AbortController | null>(null);

  useEffect(() => {
    if (passedSourceCode) {
      return () => {
        abortRef.current?.abort();
      };
    }
    let active = true;
    apiRequest<CodeDraftResponse>('/api/v1/drafts?contextType=SANDBOX')
      .then((draft) => {
        if (!active) {
          return;
        }
        if (draft.sourceCode && draft.sourceCode.trim().length > 0) {
          setSourceState({ locationKey: location.key, code: draft.sourceCode });
        }
        if (draft.stdinPayload) {
          setStdinPayload(draft.stdinPayload);
        }
      })
      .catch(() => {
        // Use default template when no draft exists
      });
    return () => {
      active = false;
      abortRef.current?.abort();
    };
  }, [location.key, passedSourceCode]);

  const handleSaveDraft = async () => {
    setError(null);
    setDraftNotice(null);
    setSavingDraft(true);
    try {
      await apiRequest<CodeDraftResponse>('/api/v1/drafts', {
        method: 'PUT',
        body: JSON.stringify({
          contextType: 'SANDBOX',
          sourceCode,
          stdinPayload,
        }),
      });
      setDraftNotice('Draft saved.');
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to save draft.');
    } finally {
      setSavingDraft(false);
    }
  };

  const handleRun = async () => {
    setError(null);
    setDraftNotice(null);
    if (new Blob([sourceCode]).size > MAX_SOURCE_BYTES) {
      setError('Source code exceeds 64 KB limit (BR-004).');
      return;
    }
    if (new Blob([stdinPayload]).size > MAX_STDIN_BYTES) {
      setError('Standard input exceeds 32 KB limit (BR-004).');
      return;
    }
    if (!sourceCode.trim()) {
      setError('Please enter Java source code before running.');
      return;
    }

    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;
    setRunning(true);

    try {
      const accepted = await apiRequest<ExecutionAcceptedResponse>('/api/v1/executions', {
        method: 'POST',
        body: JSON.stringify({ sourceCode, stdinPayload }),
      });
      setJob({
        jobId: accepted.jobId,
        jobType: 'FREEFORM',
        status: accepted.status,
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
    } catch (err) {
      if ((err as Error).name !== 'AbortError') {
        setError(err instanceof ApiClientError ? err.message : 'Execution failed.');
      }
    } finally {
      setRunning(false);
    }
  };

  return (
    <div className="mx-auto max-w-7xl space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Java 21 Execution Sandbox</h1>
          <p className="text-sm text-[var(--muted-foreground)]">
            Run isolated Java programs in a hardened container with custom stdin and live execution
            status.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              setSourceCode(DEFAULT_MAIN_JAVA);
              setStdinPayload('');
            }}
          >
            <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Reset Template</span>
          </Button>
          <Button variant="secondary" size="sm" loading={savingDraft} onClick={handleSaveDraft}>
            <Save className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Save Draft</span>
          </Button>
          <Button size="sm" loading={running} onClick={handleRun}>
            <Play className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Run Java</span>
          </Button>
        </div>
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}
      {draftNotice ? <Alert variant="success">{draftNotice}</Alert> : null}

      <div className="grid gap-4 lg:grid-cols-12">
        <div className="lg:col-span-7">
          <MonacoJavaEditor
            label="Java 21 Source Code (Main.java)"
            value={sourceCode}
            onChange={setSourceCode}
            compileError={job?.compileError}
            height="430px"
          />
        </div>

        <div className="space-y-4 lg:col-span-5">
          <Card>
            <CardContent className="pt-4">
              <Textarea
                label="Standard Input (stdin)"
                rows={4}
                value={stdinPayload}
                onChange={(e) => setStdinPayload(e.target.value)}
                placeholder="Optional input lines passed to System.in..."
              />
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Execution Console</CardTitle>
              {job ? <Badge variant={verdictVariant(job.status)}>{job.status}</Badge> : null}
            </CardHeader>
            <CardContent className="space-y-3">
              {!job ? (
                <p className="text-sm text-[var(--muted-foreground)]">
                  Click <strong>Run Java</strong> to compile and execute inside the Docker sandbox.
                </p>
              ) : (
                <>
                  {job.executionTimeMs !== null ? (
                    <p className="text-xs text-[var(--muted-foreground)] tabular-nums">
                      Runtime: {job.executionTimeMs} ms · Exit code: {job.exitCode ?? '—'}
                    </p>
                  ) : null}

                  {job.compileError ? (
                    <pre className="overflow-x-auto rounded bg-red-950/10 p-2.5 font-mono text-xs text-[var(--destructive)]">
                      {job.compileError}
                    </pre>
                  ) : null}

                  {job.stdout ? (
                    <div>
                      <p className="mb-1 text-xs font-medium text-[var(--muted-foreground)]">
                        stdout
                      </p>
                      <pre className="overflow-x-auto rounded bg-[var(--muted)] p-2.5 font-mono text-xs">
                        {job.stdout}
                      </pre>
                    </div>
                  ) : null}

                  {job.stderr ? (
                    <div>
                      <p className="mb-1 text-xs font-medium text-[var(--destructive)]">stderr</p>
                      <pre className="overflow-x-auto rounded bg-red-950/10 p-2.5 font-mono text-xs text-[var(--destructive)]">
                        {job.stderr}
                      </pre>
                    </div>
                  ) : null}

                  {job.compileError || job.stderr || job.status === 'RUNTIME_ERROR' ? (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() =>
                        openTutor({
                          mode: 'DEBUG_ERROR',
                          codeSnippet: sourceCode,
                          errorMessage: job.compileError ?? job.stderr ?? job.status,
                          contextLabel: 'Java Sandbox Error',
                        })
                      }
                    >
                      <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
                      <span>Debug with AI Tutor</span>
                    </Button>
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
