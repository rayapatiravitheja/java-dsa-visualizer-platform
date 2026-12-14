import { useMemo, useRef, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  ChevronLeft,
  ChevronRight,
  Pause,
  Play,
  RotateCcw,
  SkipBack,
  SkipForward,
  Sparkles,
} from 'lucide-react';
import {
  SHOWCASE_PLAYGROUND_META,
  getFallbackPlaygroundTrace,
  type ShowcaseSlug,
} from '@/features/public/publicShowcaseData';
import { ArrayBarRenderer } from '@/features/visualizer/renderers/ArrayBarRenderer';
import { BacktrackingBoardRenderer } from '@/features/visualizer/renderers/BacktrackingBoardRenderer';
import { DpGridRenderer } from '@/features/visualizer/renderers/DpGridRenderer';
import { StringPatternRenderer } from '@/features/visualizer/renderers/StringPatternRenderer';
import { useTracePlayer } from '@/features/visualizer/useTracePlayer';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardFooter, CardHeader, CardTitle } from '@/shared/ui/Card';
import { CodeBlock } from '@/shared/ui/CodeBlock';
import { Input } from '@/shared/ui/FormControls';
import type { PublicTracePreviewRequest, TraceResponse } from '@/types/api';

const DEFAULT_ARRAY_TEXT = '5, 1, 4, 2, 8';
const DEFAULT_KMP_TEXT = 'ababcabcabababd';
const DEFAULT_KMP_PATTERN = 'ababd';
const DEFAULT_KNAPSACK_CAPACITY = '7';
const DEFAULT_N_QUEENS_SIZE = '4';

const KNAPSACK_DEFAULT_WEIGHTS = [1, 3, 4, 5];
const KNAPSACK_DEFAULT_VALUES = [1, 4, 5, 7];

function isValidTraceResponse(payload: unknown): payload is TraceResponse {
  if (!payload || typeof payload !== 'object') {
    return false;
  }
  const candidate = payload as Partial<TraceResponse>;
  return (
    typeof candidate.algorithmSlug === 'string' &&
    typeof candidate.referenceJavaCode === 'string' &&
    Array.isArray(candidate.steps) &&
    candidate.steps.length > 0
  );
}

function parseArrayInput(raw: string): number[] | string {
  const tokens = raw
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
  if (tokens.length === 0 || tokens.length > 15) {
    return 'Enter 1 to 15 comma-separated integers (-9999 to 9999).';
  }
  const parsed: number[] = [];
  for (const token of tokens) {
    if (!/^-?\d+$/.test(token)) {
      return `Invalid integer "${token}". Use comma-separated integers.`;
    }
    const num = Number(token);
    if (!Number.isSafeInteger(num) || num < -9999 || num > 9999) {
      return `Value "${token}" must be between -9999 and 9999.`;
    }
    parsed.push(num);
  }
  return parsed;
}

export function PublicTracePlayground() {
  const [activeSlug, setActiveSlug] = useState<ShowcaseSlug>('bubble-sort');
  const [arrayText, setArrayText] = useState(DEFAULT_ARRAY_TEXT);
  const [textInput, setTextInput] = useState(DEFAULT_KMP_TEXT);
  const [patternInput, setPatternInput] = useState(DEFAULT_KMP_PATTERN);
  const [knapsackCapacityText, setKnapsackCapacityText] = useState(DEFAULT_KNAPSACK_CAPACITY);
  const [nQueensSizeText, setNQueensSizeText] = useState(DEFAULT_N_QUEENS_SIZE);

  const [tracesBySlug, setTracesBySlug] = useState<Partial<Record<ShowcaseSlug, TraceResponse>>>(
    () => ({
      'bubble-sort': getFallbackPlaygroundTrace('bubble-sort'),
      'kmp-pattern-matching': getFallbackPlaygroundTrace('kmp-pattern-matching'),
      'zero-one-knapsack': getFallbackPlaygroundTrace('zero-one-knapsack'),
      'n-queens': getFallbackPlaygroundTrace('n-queens'),
    }),
  );
  const [liveSlugs, setLiveSlugs] = useState<Partial<Record<ShowcaseSlug, boolean>>>({});
  const [runningSlugs, setRunningSlugs] = useState<Partial<Record<ShowcaseSlug, boolean>>>({});
  const [validationErrors, setValidationErrors] = useState<
    Partial<Record<ShowcaseSlug, string | null>>
  >({});
  const [statusNotices, setStatusNotices] = useState<Partial<Record<ShowcaseSlug, string | null>>>(
    {},
  );
  const activeSlugRef = useRef<ShowcaseSlug>(activeSlug);
  activeSlugRef.current = activeSlug;
  const seqBySlugRef = useRef<Record<ShowcaseSlug, number>>({
    'bubble-sort': 0,
    'kmp-pattern-matching': 0,
    'zero-one-knapsack': 0,
    'n-queens': 0,
  });

  const activeMeta = useMemo(
    () =>
      SHOWCASE_PLAYGROUND_META.find((item) => item.slug === activeSlug) ??
      SHOWCASE_PLAYGROUND_META[0],
    [activeSlug],
  );

  const activeTrace = tracesBySlug[activeSlug] ?? getFallbackPlaygroundTrace(activeSlug);
  const isLiveTrace = Boolean(liveSlugs[activeSlug]);
  const isRunning = Boolean(runningSlugs[activeSlug]);
  const validationError = validationErrors[activeSlug] ?? null;
  const statusNotice = statusNotices[activeSlug] ?? null;

  const {
    stepIndex,
    totalSteps,
    currentStep,
    isPlaying,
    canStepBack,
    canStepForward,
    togglePlay,
    next,
    prev,
    first,
    last,
    seek,
    handleKeyDown,
  } = useTracePlayer(activeTrace.steps);

  const handleSelectTab = (slug: ShowcaseSlug) => {
    activeSlugRef.current = slug;
    setActiveSlug(slug);
  };

  const buildRequestPayload = (targetSlug: ShowcaseSlug): PublicTracePreviewRequest | string => {
    if (targetSlug === 'bubble-sort') {
      const parsed = parseArrayInput(arrayText);
      if (typeof parsed === 'string') {
        return parsed;
      }
      return {
        slug: 'bubble-sort',
        arrayInput: parsed,
      };
    }

    if (targetSlug === 'kmp-pattern-matching') {
      const trimmedText = textInput.trim();
      const trimmedPattern = patternInput.trim();
      if (trimmedText.length === 0 || trimmedText.length > 64) {
        return 'Text must be between 1 and 64 characters.';
      }
      if (trimmedPattern.length === 0 || trimmedPattern.length > 32) {
        return 'Pattern must be between 1 and 32 characters.';
      }
      return {
        slug: 'kmp-pattern-matching',
        textInput: trimmedText,
        patternInput: trimmedPattern,
      };
    }

    if (targetSlug === 'zero-one-knapsack') {
      const trimmedCap = knapsackCapacityText.trim();
      if (!/^\d+$/.test(trimmedCap)) {
        return 'Capacity W must be an integer between 0 and 15.';
      }
      const cap = Number(trimmedCap);
      if (!Number.isInteger(cap) || cap < 0 || cap > 15) {
        return 'Capacity W must be an integer between 0 and 15.';
      }
      return {
        slug: 'zero-one-knapsack',
        arrayInput: KNAPSACK_DEFAULT_WEIGHTS,
        valuesInput: KNAPSACK_DEFAULT_VALUES,
        targetValue: cap,
      };
    }

    const trimmedSize = nQueensSizeText.trim();
    if (!/^\d+$/.test(trimmedSize)) {
      return 'Board Size must be an integer between 4 and 6.';
    }
    const size = Number(trimmedSize);
    if (!Number.isInteger(size) || size < 4 || size > 6) {
      return 'Board Size must be an integer between 4 and 6.';
    }
    return {
      slug: 'n-queens',
      targetValue: size,
    };
  };

  const handleRunLiveTrace = async (event: FormEvent) => {
    event.preventDefault();
    const targetSlug = activeSlug;
    setValidationErrors((prev) => ({ ...prev, [targetSlug]: null }));
    setStatusNotices((prev) => ({ ...prev, [targetSlug]: null }));

    const payload = buildRequestPayload(targetSlug);
    if (typeof payload === 'string') {
      setValidationErrors((prev) => ({ ...prev, [targetSlug]: payload }));
      return;
    }

    const reqId = ++seqBySlugRef.current[targetSlug];
    setRunningSlugs((prev) => ({ ...prev, [targetSlug]: true }));

    try {
      const res = await apiRequest<TraceResponse>('/api/v1/public/trace-preview', {
        method: 'POST',
        body: JSON.stringify(payload),
        skipAuth: true,
        skipRefresh: true,
      });

      if (seqBySlugRef.current[targetSlug] !== reqId) {
        return;
      }

      if (isValidTraceResponse(res)) {
        setTracesBySlug((prevTraces) => ({ ...prevTraces, [targetSlug]: res }));
        setLiveSlugs((prevFlags) => ({ ...prevFlags, [targetSlug]: true }));
        if (activeSlugRef.current === targetSlug) {
          first();
        }
      } else {
        const fallback = getFallbackPlaygroundTrace(targetSlug);
        setTracesBySlug((prevTraces) => ({
          ...prevTraces,
          [targetSlug]: { ...fallback, steps: [...fallback.steps] },
        }));
        setLiveSlugs((prevFlags) => ({ ...prevFlags, [targetSlug]: false }));
        setStatusNotices((prev) => ({
          ...prev,
          [targetSlug]: 'Live trace preview unavailable — showing built-in trace.',
        }));
        if (activeSlugRef.current === targetSlug) {
          first();
        }
      }
    } catch (err) {
      if (seqBySlugRef.current[targetSlug] !== reqId) {
        return;
      }
      if (err instanceof ApiClientError && err.status === 400) {
        setValidationErrors((prev) => ({ ...prev, [targetSlug]: err.message }));
      } else {
        const fallback = getFallbackPlaygroundTrace(targetSlug);
        setTracesBySlug((prevTraces) => ({
          ...prevTraces,
          [targetSlug]: { ...fallback, steps: [...fallback.steps] },
        }));
        setLiveSlugs((prevFlags) => ({ ...prevFlags, [targetSlug]: false }));
        setStatusNotices((prev) => ({
          ...prev,
          [targetSlug]: 'Live trace preview offline — showing built-in trace.',
        }));
        if (activeSlugRef.current === targetSlug) {
          first();
        }
      }
    } finally {
      if (seqBySlugRef.current[targetSlug] === reqId) {
        setRunningSlugs((prev) => ({ ...prev, [targetSlug]: false }));
      }
    }
  };

  const renderPlaygroundCanvas = () => {
    if (!currentStep) {
      return null;
    }
    const snapshot = currentStep.stateSnapshot ?? {};

    if (activeSlug === 'kmp-pattern-matching') {
      return (
        <StringPatternRenderer
          snapshot={snapshot}
          operationType={currentStep.operationType}
          variables={currentStep.variables}
        />
      );
    }

    if (activeSlug === 'zero-one-knapsack') {
      return <DpGridRenderer snapshot={snapshot} operationType={currentStep.operationType} />;
    }

    if (activeSlug === 'n-queens') {
      return (
        <BacktrackingBoardRenderer
          slug={activeSlug}
          snapshot={snapshot}
          operationType={currentStep.operationType}
        />
      );
    }

    return (
      <ArrayBarRenderer
        snapshot={snapshot}
        operationType={currentStep.operationType}
        variables={currentStep.variables}
      />
    );
  };

  return (
    <Card
      data-testid="public-trace-playground"
      tabIndex={0}
      onKeyDown={handleKeyDown}
      aria-label="Interactive public algorithm trace playground"
      className="min-w-0 overflow-hidden border-[var(--border)] bg-[var(--card)]"
    >
      <CardHeader className="flex-col items-stretch gap-3 border-b border-[var(--border)] bg-[var(--muted)]/40 pb-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <CardTitle className="flex items-center gap-2 text-base">
              <Sparkles className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
              <span>Multi-Paradigm Live Trace Sandbox</span>
            </CardTitle>
            <p className="mt-0.5 text-xs text-[var(--muted-foreground)]">{activeMeta.shortDesc}</p>
          </div>
          <div className="flex items-center gap-1.5">
            <Badge variant="outline" className="font-mono text-[11px]">
              {activeMeta.categoryBadge}
            </Badge>
            <Badge variant={isLiveTrace ? 'success' : 'primary'}>
              {isLiveTrace ? 'Live Trace' : 'Interactive Preview'}
            </Badge>
          </div>
        </div>

        <div
          role="tablist"
          aria-label="Showcase algorithm paradigms"
          className="flex flex-wrap gap-1.5"
        >
          {SHOWCASE_PLAYGROUND_META.map((item) => {
            const isSelected = item.slug === activeSlug;
            return (
              <button
                key={item.slug}
                type="button"
                role="tab"
                aria-selected={isSelected}
                onClick={() => handleSelectTab(item.slug)}
                className={
                  isSelected
                    ? 'cursor-pointer rounded-md border border-[var(--primary)] bg-[var(--primary)] px-2.5 py-1 text-xs font-semibold text-[var(--primary-foreground)] transition-colors'
                    : 'cursor-pointer rounded-md border border-[var(--border)] bg-[var(--card)] px-2.5 py-1 text-xs font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]'
                }
              >
                {item.label}
              </button>
            );
          })}
        </div>
      </CardHeader>

      <CardContent className="space-y-3 pt-4">
        <form
          onSubmit={(e) => void handleRunLiveTrace(e)}
          className="flex flex-wrap items-end gap-2"
        >
          {activeSlug === 'bubble-sort' ? (
            <div className="min-w-[180px] flex-1">
              <Input
                label="Array"
                value={arrayText}
                onChange={(e) => setArrayText(e.target.value)}
                placeholder="5, 1, 4, 2, 8"
                className="font-mono text-xs"
              />
            </div>
          ) : null}

          {activeSlug === 'kmp-pattern-matching' ? (
            <>
              <div className="min-w-[150px] flex-1">
                <Input
                  label="Text"
                  value={textInput}
                  onChange={(e) => setTextInput(e.target.value)}
                  className="font-mono text-xs"
                />
              </div>
              <div className="min-w-[110px] flex-1">
                <Input
                  label="Pattern"
                  value={patternInput}
                  onChange={(e) => setPatternInput(e.target.value)}
                  className="font-mono text-xs"
                />
              </div>
            </>
          ) : null}

          {activeSlug === 'zero-one-knapsack' ? (
            <>
              <div className="w-32">
                <Input
                  label="Capacity W"
                  type="number"
                  min={0}
                  max={15}
                  value={knapsackCapacityText}
                  onChange={(e) => setKnapsackCapacityText(e.target.value)}
                  className="font-mono text-xs"
                />
              </div>
              <p className="pb-2 font-mono text-[11px] text-[var(--muted-foreground)]">
                Items: (1,1) (3,4) (4,5) (5,7)
              </p>
            </>
          ) : null}

          {activeSlug === 'n-queens' ? (
            <div className="w-36">
              <Input
                label="Board Size"
                type="number"
                min={4}
                max={6}
                value={nQueensSizeText}
                onChange={(e) => setNQueensSizeText(e.target.value)}
                className="font-mono text-xs"
              />
            </div>
          ) : null}

          <Button type="submit" size="sm" loading={isRunning}>
            <Play className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Run Live Trace</span>
          </Button>
        </form>

        {validationError ? <Alert variant="destructive">{validationError}</Alert> : null}
        {statusNotice ? <Alert variant="info">{statusNotice}</Alert> : null}

        <div className="min-w-0">{renderPlaygroundCanvas()}</div>

        <div
          className="flex flex-wrap items-center justify-between gap-2 rounded-md border border-[var(--border)] bg-[var(--muted)]/50 px-3 py-2 text-xs"
          aria-live="polite"
        >
          <span className="min-w-0 flex-1 text-[var(--foreground)]">
            {currentStep?.explanation ?? 'Step ready.'}
          </span>
          {currentStep ? (
            <Badge variant="accent" className="shrink-0 font-mono text-[10px]">
              {currentStep.operationType}
            </Badge>
          ) : null}
        </div>

        <div className="space-y-2 border-t border-[var(--border)] pt-2">
          <div className="flex items-center gap-3">
            <input
              type="range"
              aria-label="Seek trace step"
              min={0}
              max={Math.max(0, totalSteps - 1)}
              value={stepIndex}
              disabled={totalSteps === 0}
              onChange={(e) => seek(Number(e.target.value))}
              className="h-2 flex-1 cursor-pointer accent-[var(--primary)]"
            />
            <span className="min-w-[82px] text-right font-mono text-xs font-medium text-[var(--muted-foreground)] tabular-nums">
              Step {totalSteps > 0 ? stepIndex + 1 : 0} / {totalSteps}
            </span>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-1">
              <Button
                size="sm"
                variant="outline"
                aria-label="First step"
                disabled={!canStepBack}
                onClick={first}
              >
                <SkipBack className="h-3.5 w-3.5" aria-hidden="true" />
              </Button>
              <Button
                size="sm"
                variant="outline"
                aria-label="Previous step"
                disabled={!canStepBack}
                onClick={prev}
              >
                <ChevronLeft className="h-3.5 w-3.5" aria-hidden="true" />
              </Button>
              <Button
                size="sm"
                aria-label={isPlaying ? 'Pause playback' : 'Play playback'}
                disabled={totalSteps === 0}
                onClick={togglePlay}
              >
                {isPlaying ? (
                  <Pause className="h-3.5 w-3.5" aria-hidden="true" />
                ) : (
                  <Play className="h-3.5 w-3.5" aria-hidden="true" />
                )}
                <span>{isPlaying ? 'Pause' : 'Play'}</span>
              </Button>
              <Button
                size="sm"
                variant="outline"
                aria-label="Next step"
                disabled={!canStepForward}
                onClick={next}
              >
                <ChevronRight className="h-3.5 w-3.5" aria-hidden="true" />
              </Button>
              <Button
                size="sm"
                variant="outline"
                aria-label="Last step"
                disabled={!canStepForward}
                onClick={last}
              >
                <SkipForward className="h-3.5 w-3.5" aria-hidden="true" />
              </Button>
              <Button size="sm" variant="ghost" aria-label="Reset playback" onClick={first}>
                <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Reset</span>
              </Button>
            </div>
          </div>
        </div>

        <CodeBlock
          code={activeTrace.referenceJavaCode}
          activeLine={currentStep?.activeLine}
          title="Synchronized Java 21 Snippet"
          bodyClassName="max-h-40 overflow-y-auto leading-5"
        />
      </CardContent>

      <CardFooter className="bg-[var(--muted)]/30">
        <span className="font-mono text-[11px] text-[var(--muted-foreground)]">
          Space: Play/Pause · ←/→: Step
        </span>
        <Link
          to={`/visualizer/${activeSlug}`}
          className="inline-flex h-8 items-center gap-1.5 rounded-md border border-[var(--border)] bg-[var(--background)] px-3 text-xs font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
        >
          <span>Open Full Visualizer</span>
          <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
        </Link>
      </CardFooter>
    </Card>
  );
}
