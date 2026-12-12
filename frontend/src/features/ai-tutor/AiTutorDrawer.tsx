import { useEffect, useState, type FormEvent } from 'react';
import { Bot, Send, Sparkles } from 'lucide-react';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Drawer } from '@/shared/ui/Drawer';
import { Textarea } from '@/shared/ui/FormControls';
import { MarkdownView } from '@/shared/ui/MarkdownView';
import type {
  AiQuotaStatusResponse,
  AiTutorAskRequest,
  AiTutorMode,
  AiTutorResponse,
} from '@/types/api';

const MODES: Array<{ value: AiTutorMode; label: string }> = [
  { value: 'EXPLAIN_ALGORITHM', label: 'Explain Algorithm' },
  { value: 'EXPLAIN_CODE', label: 'Explain Code' },
  { value: 'HINT', label: 'Get Hint' },
  { value: 'DEBUG_ERROR', label: 'Debug Error' },
  { value: 'GENERATE_PRACTICE_QUESTION', label: 'Practice Q (P2)' },
];

const QUICK_PROMPTS: Record<AiTutorMode, string> = {
  EXPLAIN_ALGORITHM: 'Explain the key invariant and time/space complexity of this algorithm.',
  EXPLAIN_CODE: 'Walk me through this Java code step by step and note key edge cases.',
  HINT: 'Give me a Socratic hint for the next step without revealing the full code.',
  DEBUG_ERROR: 'Why is this compiler or runtime error happening, and what boundary should I fix?',
  GENERATE_PRACTICE_QUESTION:
    'Generate a topic-aligned Java DSA practice question with sample input and check outline.',
};

export function AiTutorDrawer() {
  const { open, launchContext, closeTutor } = useAiTutor();
  const [modeOverride, setModeOverride] = useState<{
    ctx: typeof launchContext;
    mode: AiTutorMode;
  } | null>(null);
  const mode =
    modeOverride && modeOverride.ctx === launchContext
      ? modeOverride.mode
      : (launchContext.mode ?? 'HINT');
  const [prompt, setPrompt] = useState('');
  const [quota, setQuota] = useState<AiQuotaStatusResponse | null>(null);
  const [responseState, setResponseState] = useState<{
    ctx: typeof launchContext;
    data: AiTutorResponse;
  } | null>(null);
  const [errorState, setErrorState] = useState<{
    ctx: typeof launchContext;
    message: string;
  } | null>(null);
  const [loading, setLoading] = useState(false);

  const response = responseState && responseState.ctx === launchContext ? responseState.data : null;
  const error = errorState && errorState.ctx === launchContext ? errorState.message : null;

  useEffect(() => {
    if (!open) {
      return;
    }
    let active = true;
    apiRequest<AiQuotaStatusResponse>('/api/v1/ai/tutor/quota')
      .then((q) => {
        if (active) {
          setQuota(q);
        }
      })
      .catch(() => {
        // Non-fatal quota status fetch
      });
    return () => {
      active = false;
    };
  }, [open]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setErrorState(null);
    if (prompt.trim().length < 3) {
      setErrorState({
        ctx: launchContext,
        message: 'Please enter at least 3 characters for your question.',
      });
      return;
    }
    setLoading(true);
    try {
      const payload: AiTutorAskRequest = {
        mode,
        prompt: prompt.trim(),
        lessonId: launchContext.lessonId ?? null,
        challengeId: launchContext.challengeId ?? null,
        algorithmSlug: launchContext.algorithmSlug ?? null,
        codeSnippet: launchContext.codeSnippet ?? null,
        errorMessage: launchContext.errorMessage ?? null,
      };
      const res = await apiRequest<AiTutorResponse>('/api/v1/ai/tutor/ask', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      setResponseState({ ctx: launchContext, data: res });
      setQuota((prev) =>
        prev
          ? {
              ...prev,
              remainingToday: res.remainingUserDailyQuota,
              usedToday:
                res.providerUsed === 'GEMINI'
                  ? Math.min(prev.dailyLimit, prev.usedToday + 1)
                  : prev.usedToday,
            }
          : prev,
      );
    } catch (err) {
      setErrorState({
        ctx: launchContext,
        message: err instanceof ApiClientError ? err.message : 'Unable to reach AI Tutor.',
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <Drawer open={open} title="AlgoViz AI Tutor" side="right" onClose={closeTutor}>
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 text-xs font-medium text-[var(--muted-foreground)]">
            <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
            <span>{launchContext.contextLabel ?? 'Contextual DSA Tutor'}</span>
          </div>
          {quota ? (
            <Badge variant={quota.remainingToday > 0 ? 'accent' : 'warning'}>
              {quota.remainingToday} / {quota.dailyLimit} remaining today
            </Badge>
          ) : null}
        </div>

        {(launchContext.codeSnippet || launchContext.errorMessage) && (
          <div className="flex flex-wrap gap-1.5">
            {launchContext.codeSnippet ? (
              <Badge variant="outline">Code Context Attached</Badge>
            ) : null}
            {launchContext.errorMessage ? (
              <Badge variant="warning">Error Diagnostics Attached</Badge>
            ) : null}
          </div>
        )}

        <div className="flex flex-wrap gap-1.5" role="group" aria-label="AI Tutor Modes">
          {MODES.map((m) => (
            <Button
              key={m.value}
              size="sm"
              variant={mode === m.value ? 'primary' : 'outline'}
              onClick={() => setModeOverride({ ctx: launchContext, mode: m.value })}
            >
              {m.label}
            </Button>
          ))}
        </div>

        {mode === 'HINT' ? (
          <Alert variant="info" title="Socratic Hint Mode">
            Full Java solutions are withheld in Hint mode so you build algorithmic reasoning step by
            step.
          </Alert>
        ) : null}

        {quota && !quota.aiEnabled ? (
          <Alert variant="warning" title="Offline Curriculum Fallback">
            External AI is currently disabled; questions use verified curriculum notes and
            deterministic study guidance without consuming daily quota.
          </Alert>
        ) : null}

        <form onSubmit={handleSubmit} className="space-y-3">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs text-[var(--muted-foreground)]">Quick starter:</span>
            <Button
              type="button"
              size="sm"
              variant="outline"
              onClick={() => setPrompt(QUICK_PROMPTS[mode])}
            >
              <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Use Suggested Prompt</span>
            </Button>
          </div>
          <Textarea
            label="Your Question"
            rows={3}
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            placeholder={QUICK_PROMPTS[mode]}
            maxLength={4000}
            required
          />
          <Button type="submit" className="w-full" loading={loading}>
            <Send className="h-4 w-4" aria-hidden="true" />
            <span>Ask AI Tutor</span>
          </Button>
        </form>

        {error ? <Alert variant="destructive">{error}</Alert> : null}

        {response ? (
          <div className="space-y-3 rounded-lg border border-[var(--border)] bg-[var(--muted)]/40 p-3.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <Badge
                variant={
                  response.fallbackUsed
                    ? 'warning'
                    : response.providerUsed === 'CACHE'
                      ? 'outline'
                      : 'accent'
                }
              >
                {response.fallbackUsed
                  ? 'Fallback Mode'
                  : response.providerUsed === 'CACHE'
                    ? 'Cached Response'
                    : 'Live Gemini'}
              </Badge>
              {response.referencedSources.length > 0 ? (
                <span className="text-[11px] text-[var(--muted-foreground)]">
                  Sources: {response.referencedSources.join(', ')}
                </span>
              ) : null}
            </div>
            <MarkdownView content={response.answerMarkdown} />
          </div>
        ) : null}
      </div>
    </Drawer>
  );
}
