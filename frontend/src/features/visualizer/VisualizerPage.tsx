import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import {
  Bot,
  ChevronLeft,
  ChevronRight,
  Code2,
  FolderKanban,
  HelpCircle,
  Pause,
  Play,
  PlayCircle,
  RotateCcw,
  SkipBack,
  SkipForward,
} from 'lucide-react';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { AlgorithmCatalogBrowser } from '@/features/visualizer/AlgorithmCatalogBrowser';
import {
  ALGORITHM_CATEGORIES,
  normalizeAlgorithmCategory,
  sortCatalogItems,
  wrapSnippetForSandbox,
} from '@/features/visualizer/algorithmCategories';
import { ArrayBarRenderer } from '@/features/visualizer/renderers/ArrayBarRenderer';
import { BacktrackingBoardRenderer } from '@/features/visualizer/renderers/BacktrackingBoardRenderer';
import { DpGridRenderer } from '@/features/visualizer/renderers/DpGridRenderer';
import { GraphRenderer } from '@/features/visualizer/renderers/GraphRenderer';
import { LinearStructureRenderer } from '@/features/visualizer/renderers/LinearStructureRenderer';
import { StringPatternRenderer } from '@/features/visualizer/renderers/StringPatternRenderer';
import { TreeRenderer } from '@/features/visualizer/renderers/TreeRenderer';
import {
  PLAYBACK_SPEEDS,
  useTracePlayer,
  type PlaybackSpeed,
} from '@/features/visualizer/useTracePlayer';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { CodeBlock } from '@/shared/ui/CodeBlock';
import { Input, Select } from '@/shared/ui/FormControls';
import type {
  AlgorithmCategory,
  AlgorithmDetailResponse,
  AlgorithmSummary,
  DsOperation,
  TraceResponse,
} from '@/types/api';

const DS_STRUCTURES = [
  'stack',
  'queue',
  'linked-list',
  'bst',
  'heap',
  'binary-heap',
  'avl',
] as const;

const DS_LAB_ENDPOINT_SLUG: Record<string, string> = {
  'binary-heap': 'heap',
};

const DS_OPS_BY_STRUCTURE: Record<string, DsOperation[]> = {
  stack: ['PUSH', 'POP'],
  queue: ['ENQUEUE', 'DEQUEUE'],
  'linked-list': ['INSERT_HEAD', 'INSERT_TAIL', 'DELETE_VALUE'],
  bst: ['INSERT_NODE', 'DELETE_VALUE', 'SEARCH'],
  heap: ['INSERT_NODE', 'EXTRACT_ROOT'],
  'binary-heap': ['INSERT_NODE', 'EXTRACT_ROOT'],
  avl: ['INSERT_NODE', 'DELETE_VALUE', 'SEARCH'],
};

const VALUE_LESS_DS_OPS = new Set<DsOperation>(['POP', 'DEQUEUE', 'EXTRACT_ROOT']);

function getTargetValueLabel(slug: string): string {
  if (slug === 'sliding-window-fixed') {
    return 'Window Size (k)';
  }
  if (slug === 'coin-change-dp') {
    return 'Target Amount';
  }
  if (slug === 'zero-one-knapsack') {
    return 'Capacity W';
  }
  if (slug === 'n-queens') {
    return 'Board Size N';
  }
  return 'Target Value';
}

function formatGraphEdges(rawGraphInput: unknown): { edgesText: string; startText: string } {
  if (typeof rawGraphInput !== 'object' || rawGraphInput === null) {
    return { edgesText: '0-1, 0-2, 1-3, 2-4, 3-5', startText: '0' };
  }
  const obj = rawGraphInput as Record<string, unknown>;
  const startText = typeof obj.start === 'number' ? String(obj.start) : '0';
  if (!Array.isArray(obj.edges) || obj.edges.length === 0) {
    return { edgesText: '0-1, 0-2, 1-3, 2-4, 3-5', startText };
  }
  const formatted = obj.edges
    .filter((e): e is number[] => Array.isArray(e) && e.length >= 2)
    .map((tuple) =>
      tuple.length >= 3 ? `${tuple[0]}-${tuple[1]}:${tuple[2]}` : `${tuple[0]}-${tuple[1]}`,
    )
    .join(', ');
  return { edgesText: formatted || '0-1, 0-2, 1-3, 2-4, 3-5', startText };
}

function parseGraphEdgesInput(
  edgesText: string,
  requireNonNegativeWeights: boolean,
): { edges: number[][]; vertices: Set<number> } | string {
  const tokens = edgesText
    .split(',')
    .map((s) => s.trim())
    .filter((s) => s.length > 0);
  if (tokens.length === 0 || tokens.length > 60) {
    return 'Graph input must contain between 1 and 60 edges (e.g. 0-1, 1-2).';
  }
  const edges: number[][] = [];
  const vertices = new Set<number>();
  for (const token of tokens) {
    const match = /^(-?\d+)\s*[-–]\s*(-?\d+)(?:\s*:\s*(-?\d+))?$/.exec(token);
    if (!match) {
      return `Invalid edge "${token}". Use format u-v or u-v:weight.`;
    }
    const u = Number(match[1]);
    const v = Number(match[2]);
    vertices.add(u);
    vertices.add(v);
    if (match[3] !== undefined) {
      const w = Number(match[3]);
      if (requireNonNegativeWeights && w < 0) {
        return 'Edge weights must be non-negative integers.';
      }
      edges.push([u, v, w]);
    } else {
      edges.push([u, v]);
    }
  }
  if (vertices.size > 20) {
    return 'Graph cannot exceed 20 vertices (BR-002).';
  }
  return { edges, vertices };
}

export function VisualizerPage({ dsLabDefault = false }: { dsLabDefault?: boolean }) {
  const { slug } = useParams<{ slug: string }>();
  const location = useLocation();
  const navigate = useNavigate();
  const { openTutor } = useAiTutor();
  const isDsLabRoute = dsLabDefault || location.pathname.startsWith('/ds-lab');

  const [catalog, setCatalog] = useState<AlgorithmSummary[]>([]);
  const [slugSelection, setSlugSelection] = useState<{
    routeSlug: string | undefined;
    value: string;
  } | null>(null);
  const selectedSlug =
    slugSelection && slugSelection.routeSlug === slug
      ? slugSelection.value
      : (slug ?? (isDsLabRoute ? 'stack' : 'bubble-sort'));

  const [detail, setDetail] = useState<AlgorithmDetailResponse | null>(null);
  const [trace, setTrace] = useState<TraceResponse | null>(null);
  const [arrayInputText, setArrayInputText] = useState('5, 1, 4, 2, 8');
  const [valuesInputText, setValuesInputText] = useState('1, 4, 5, 7');
  const [targetValueText, setTargetValueText] = useState('4');
  const [textInputText, setTextInputText] = useState('ababcabcabababd');
  const [patternInputText, setPatternInputText] = useState('ababd');
  const [graphEdgesText, setGraphEdgesText] = useState('0-1, 0-2, 1-3, 2-4, 3-5');
  const [graphStartText, setGraphStartText] = useState('0');

  const [dsOp, setDsOp] = useState<DsOperation>('PUSH');
  const [dsValueText, setDsValueText] = useState('42');
  const [dsState, setDsState] = useState<Record<string, unknown>>({ items: [10, 20] });
  const [mobileTab, setMobileTab] = useState<'canvas' | 'code' | 'vars'>('canvas');
  const [showShortcuts, setShowShortcuts] = useState(false);
  const [catalogBrowserOverride, setCatalogBrowserOverride] = useState<{
    routeSlug: string | undefined;
    isDsLab: boolean;
    open: boolean;
  } | null>(null);
  const showCatalogBrowser =
    !isDsLabRoute &&
    (catalogBrowserOverride &&
    catalogBrowserOverride.routeSlug === slug &&
    catalogBrowserOverride.isDsLab === isDsLabRoute
      ? catalogBrowserOverride.open
      : !slug);
  const [error, setError] = useState<string | null>(null);

  const player = useTracePlayer(trace?.steps ?? []);
  const {
    stepIndex,
    totalSteps,
    currentStep,
    isPlaying,
    canStepBack,
    canStepForward,
    speed,
    setSpeed,
    togglePlay,
    pause,
    next,
    prev,
    first,
    last,
    seek,
    handleKeyDown,
  } = player;

  useEffect(() => {
    let active = true;
    apiRequest<AlgorithmSummary[]>('/api/v1/algorithms')
      .then((list) => {
        if (!active) {
          return;
        }
        setCatalog(list);
      })
      .catch(() => {
        // Catalog fallback handled gracefully
      });
    return () => {
      active = false;
    };
  }, []);

  const applyAlgorithmBundle = (
    algoSlug: string,
    algoDetail: AlgorithmDetailResponse,
    initialTrace: TraceResponse | null,
  ) => {
    setDetail(algoDetail);
    const defArr = algoDetail.defaultInput?.arrayInput;
    if (Array.isArray(defArr)) {
      setArrayInputText(defArr.join(', '));
    }
    const defValues = algoDetail.defaultInput?.valuesInput;
    if (Array.isArray(defValues)) {
      setValuesInputText(defValues.join(', '));
    }
    const defTarget = algoDetail.defaultInput?.targetValue;
    if (typeof defTarget === 'number') {
      setTargetValueText(String(defTarget));
    }
    const defText = algoDetail.defaultInput?.textInput;
    if (typeof defText === 'string') {
      setTextInputText(defText);
    }
    const defPattern = algoDetail.defaultInput?.patternInput;
    if (typeof defPattern === 'string') {
      setPatternInputText(defPattern);
    }
    if (algoDetail.category === 'GRAPH') {
      const formatted = formatGraphEdges(algoDetail.defaultInput?.graphInput);
      setGraphEdgesText(formatted.edgesText);
      setGraphStartText(formatted.startText);
    }
    setTrace(initialTrace);
    const finalSnapshot = initialTrace?.steps[initialTrace.steps.length - 1]?.stateSnapshot;
    if (finalSnapshot) {
      setDsState(finalSnapshot);
    }
    const ops = DS_OPS_BY_STRUCTURE[algoSlug];
    if (ops && ops.length > 0) {
      setDsOp(ops[0]);
    }
  };

  useEffect(() => {
    let active = true;
    apiRequest<AlgorithmDetailResponse>(`/api/v1/algorithms/${selectedSlug}`)
      .then(async (algoDetail) => {
        if (!algoDetail.traceSupported) {
          return { algoDetail, initialTrace: null };
        }
        const initialTrace = await apiRequest<TraceResponse>(
          `/api/v1/algorithms/${selectedSlug}/trace`,
          {
            method: 'POST',
            body: JSON.stringify(algoDetail.defaultInput ?? {}),
          },
        );
        return { algoDetail, initialTrace };
      })
      .then(({ algoDetail, initialTrace }) => {
        if (!active) {
          return;
        }
        setError(null);
        applyAlgorithmBundle(selectedSlug, algoDetail, initialTrace);
      })
      .catch((err) => {
        if (!active) {
          return;
        }
        setError(
          err instanceof ApiClientError ? err.message : 'Unable to load visualization trace.',
        );
      });
    return () => {
      active = false;
    };
  }, [selectedSlug]);

  const handleResetTrace = async (algoSlug: string) => {
    pause();
    setError(null);
    try {
      const algoDetail = await apiRequest<AlgorithmDetailResponse>(
        `/api/v1/algorithms/${algoSlug}`,
      );
      if (!algoDetail.traceSupported) {
        applyAlgorithmBundle(algoSlug, algoDetail, null);
        return;
      }
      const initialTrace = await apiRequest<TraceResponse>(`/api/v1/algorithms/${algoSlug}/trace`, {
        method: 'POST',
        body: JSON.stringify(algoDetail.defaultInput ?? {}),
      });
      applyAlgorithmBundle(algoSlug, algoDetail, initialTrace);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Unable to load visualization trace.');
    }
  };

  const isGraphInput = detail?.category === 'GRAPH';
  const hasTextDefault =
    detail?.defaultInput?.textInput !== undefined ||
    detail?.defaultInput?.patternInput !== undefined;
  const hasArrayDefault = detail?.defaultInput?.arrayInput !== undefined;
  const hasValuesDefault = detail?.defaultInput?.valuesInput !== undefined;
  const hasTargetDefault = detail?.defaultInput?.targetValue !== undefined;
  const isScalarOnlyInput =
    !isGraphInput && !hasTextDefault && !hasArrayDefault && hasTargetDefault;
  const isDpStringInput = hasTextDefault && detail?.category === 'DYNAMIC_PROGRAMMING';
  const maxArrayLen = detail?.maxInputSize && detail.maxInputSize < 30 ? detail.maxInputSize : 30;

  const handleApplyInput = async () => {
    setError(null);
    pause();

    if (isGraphInput) {
      const parsedGraph = parseGraphEdgesInput(graphEdgesText, selectedSlug === 'dijkstra');
      if (typeof parsedGraph === 'string') {
        setError(parsedGraph);
        return;
      }
      const startNum = Number(graphStartText);
      if (!Number.isInteger(startNum) || !parsedGraph.vertices.has(startNum)) {
        setError('Start node must be an integer vertex present in the graph.');
        return;
      }
      try {
        const nextTrace = await apiRequest<TraceResponse>(
          `/api/v1/algorithms/${selectedSlug}/trace`,
          {
            method: 'POST',
            body: JSON.stringify({
              graphInput: { start: startNum, edges: parsedGraph.edges },
            }),
          },
        );
        setTrace(nextTrace);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Failed to generate graph trace.');
      }
      return;
    }

    if (hasTextDefault) {
      const trimmedText = textInputText.trim();
      const trimmedPattern = patternInputText.trim();
      const maxTextLen = detail?.maxInputSize ?? (isDpStringInput ? 12 : 64);
      const maxPatternLen = isDpStringInput ? (detail?.maxInputSize ?? 12) : 32;
      if (trimmedText.length === 0 || trimmedPattern.length === 0) {
        setError(
          `Both ${isDpStringInput ? 'String A and String B' : 'text and pattern'} inputs must be non-empty.`,
        );
        return;
      }
      if (trimmedText.length > maxTextLen) {
        setError(
          `${isDpStringInput ? 'String A' : 'Text'} cannot exceed ${maxTextLen} characters.`,
        );
        return;
      }
      if (trimmedPattern.length > maxPatternLen) {
        setError(
          `${isDpStringInput ? 'String B' : 'Pattern'} cannot exceed ${maxPatternLen} characters.`,
        );
        return;
      }
      try {
        const nextTrace = await apiRequest<TraceResponse>(
          `/api/v1/algorithms/${selectedSlug}/trace`,
          {
            method: 'POST',
            body: JSON.stringify({ textInput: trimmedText, patternInput: trimmedPattern }),
          },
        );
        setTrace(nextTrace);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Failed to generate trace.');
      }
      return;
    }

    if (isScalarOnlyInput) {
      const trimmed = targetValueText.trim();
      const scalarValue = Number(trimmed);
      const minN = selectedSlug === 'sieve-of-eratosthenes' ? 2 : 1;
      const maxN = detail?.maxInputSize ?? 30;
      if (
        trimmed === '' ||
        !Number.isInteger(scalarValue) ||
        scalarValue < minN ||
        scalarValue > maxN
      ) {
        setError(`Input N must be an integer between ${minN} and ${maxN}.`);
        return;
      }
      try {
        const nextTrace = await apiRequest<TraceResponse>(
          `/api/v1/algorithms/${selectedSlug}/trace`,
          {
            method: 'POST',
            body: JSON.stringify({ targetValue: scalarValue }),
          },
        );
        setTrace(nextTrace);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Failed to generate trace.');
      }
      return;
    }

    const parsed = arrayInputText
      .split(',')
      .map((s) => s.trim())
      .filter((s) => s.length > 0)
      .map((s) => Number(s));

    if (
      parsed.length < 1 ||
      parsed.length > maxArrayLen ||
      parsed.some((n) => !Number.isInteger(n))
    ) {
      setError(
        maxArrayLen === 30
          ? 'Custom array input must contain between 1 and 30 integers (BR-002).'
          : `Custom array input must contain between 1 and ${maxArrayLen} integers.`,
      );
      return;
    }

    if (hasValuesDefault && parsed.some((w) => w < 1 || w > 50)) {
      setError('Each item weight must be an integer between 1 and 50.');
      return;
    }

    let parsedValues: number[] | undefined;
    if (hasValuesDefault) {
      parsedValues = valuesInputText
        .split(',')
        .map((s) => s.trim())
        .filter((s) => s.length > 0)
        .map((s) => Number(s));
      if (
        parsedValues.length !== parsed.length ||
        parsedValues.some((v) => !Number.isInteger(v) || v < 0 || v > 9999)
      ) {
        setError(
          `Values must contain ${parsed.length} integers between 0 and 9999 matching the weights count.`,
        );
        return;
      }
    }

    const needsTargetParam = hasTargetDefault || detail?.category === 'SEARCHING';
    let targetNum: number | undefined;
    if (needsTargetParam) {
      if (selectedSlug === 'zero-one-knapsack' && targetValueText.trim() === '') {
        setError('Enter a non-negative Capacity W between 0 and 15.');
        return;
      }
      if (targetValueText.trim() !== '') {
        const parsedTarget = Number(targetValueText);
        if (!Number.isInteger(parsedTarget)) {
          setError(`${getTargetValueLabel(selectedSlug)} must be an integer.`);
          return;
        }
        if (selectedSlug === 'zero-one-knapsack' && (parsedTarget < 0 || parsedTarget > 15)) {
          setError('Capacity W must be an integer between 0 and 15.');
          return;
        }
        targetNum = parsedTarget;
      }
    }

    try {
      const nextTrace = await apiRequest<TraceResponse>(
        `/api/v1/algorithms/${selectedSlug}/trace`,
        {
          method: 'POST',
          body: JSON.stringify({
            arrayInput: parsed,
            ...(parsedValues !== undefined ? { valuesInput: parsedValues } : {}),
            ...(targetNum !== undefined ? { targetValue: targetNum } : {}),
          }),
        },
      );
      setTrace(nextTrace);
      const finalSnapshot = nextTrace.steps[nextTrace.steps.length - 1]?.stateSnapshot;
      if (finalSnapshot) {
        setDsState(finalSnapshot);
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Failed to generate trace.');
    }
  };

  const handleRunDsOperation = async () => {
    setError(null);
    pause();
    const needsValue = !VALUE_LESS_DS_OPS.has(dsOp);
    const val = !needsValue ? null : dsValueText.trim() === '' ? null : Number(dsValueText);
    if (needsValue && (val === null || !Number.isInteger(val))) {
      setError('Please enter a valid integer value for this operation.');
      return;
    }
    const dsEndpointSlug = DS_LAB_ENDPOINT_SLUG[selectedSlug] ?? selectedSlug;
    try {
      const resp = await apiRequest<TraceResponse>(`/api/v1/ds-lab/${dsEndpointSlug}/step`, {
        method: 'POST',
        body: JSON.stringify({ operation: dsOp, value: val, currentState: dsState }),
      });
      setTrace(resp);
      const finalSnapshot = resp.steps[resp.steps.length - 1]?.stateSnapshot;
      if (finalSnapshot) {
        setDsState(finalSnapshot);
      }
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'DS Lab operation failed.');
    }
  };

  const snapshot = currentStep?.stateSnapshot ?? {};
  const isDsStructure = (DS_STRUCTURES as readonly string[]).includes(selectedSlug);
  const isReferenceOnly = detail?.traceSupported === false;

  const groupedCatalogOptions = useMemo(() => {
    const visible = catalog.filter((a) => (!isDsLabRoute ? true : a.isDsLab));
    const byCategory = new Map<AlgorithmCategory, AlgorithmSummary[]>();
    for (const item of visible) {
      const cat = normalizeAlgorithmCategory(item.category);
      if (!byCategory.has(cat)) {
        byCategory.set(cat, []);
      }
      byCategory.get(cat)!.push(item);
    }
    return ALGORITHM_CATEGORIES.map((meta) => ({
      meta,
      items: sortCatalogItems(byCategory.get(meta.category) ?? []),
    })).filter((group) => group.items.length > 0);
  }, [catalog, isDsLabRoute]);

  const selectAlgorithm = (nextSlug: string, collapseBrowser = false) => {
    pause();
    setSlugSelection({ routeSlug: slug, value: nextSlug });
    if (collapseBrowser) {
      setCatalogBrowserOverride({
        routeSlug: isDsLabRoute ? slug : nextSlug,
        isDsLab: isDsLabRoute,
        open: false,
      });
    } else if (!isDsLabRoute && slug === undefined) {
      setCatalogBrowserOverride({
        routeSlug: nextSlug,
        isDsLab: false,
        open: showCatalogBrowser,
      });
    }
    navigate(isDsLabRoute ? '/ds-lab' : `/visualizer/${nextSlug}`, { replace: true });
  };

  const renderVisualizationCanvas = () => {
    if (!currentStep) {
      return (
        <div className="flex min-h-[240px] items-center justify-center rounded-lg bg-[var(--muted)] p-4 text-sm text-[var(--muted-foreground)]">
          Select an algorithm or run a trace.
        </div>
      );
    }

    if ('grid' in snapshot) {
      return <DpGridRenderer snapshot={snapshot} operationType={currentStep.operationType} />;
    }

    if ('text' in snapshot && 'pattern' in snapshot) {
      return (
        <StringPatternRenderer
          snapshot={snapshot}
          operationType={currentStep.operationType}
          variables={currentStep.variables}
        />
      );
    }

    if ('board' in snapshot || 'solutions' in snapshot) {
      return (
        <BacktrackingBoardRenderer
          slug={selectedSlug}
          snapshot={snapshot}
          operationType={currentStep.operationType}
        />
      );
    }

    if (
      detail?.category === 'LINEAR_DS' ||
      selectedSlug === 'stack' ||
      selectedSlug === 'queue' ||
      selectedSlug === 'linked-list'
    ) {
      return (
        <LinearStructureRenderer
          slug={selectedSlug}
          snapshot={snapshot}
          operationType={currentStep.operationType}
        />
      );
    }

    if (
      detail?.category === 'TREE' ||
      selectedSlug === 'bst' ||
      selectedSlug === 'avl' ||
      selectedSlug === 'binary-heap' ||
      selectedSlug === 'heap'
    ) {
      return (
        <TreeRenderer
          slug={selectedSlug}
          snapshot={snapshot}
          operationType={currentStep.operationType}
        />
      );
    }

    if (
      detail?.category === 'GRAPH' ||
      selectedSlug === 'bfs' ||
      selectedSlug === 'dfs' ||
      selectedSlug === 'dijkstra'
    ) {
      return (
        <GraphRenderer
          slug={selectedSlug}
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
    <div
      className="mx-auto max-w-7xl space-y-4"
      tabIndex={0}
      onKeyDown={handleKeyDown}
      aria-label="Algorithm Visualization Workspace"
    >
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            {detail?.name ?? (isDsLabRoute ? 'Data Structures Lab' : 'Algorithm Visualizer')}
          </h1>
          <div className="mt-1 flex flex-wrap items-center gap-2">
            {detail ? (
              <>
                {detail.subCategory ? <Badge variant="default">{detail.subCategory}</Badge> : null}
                <Badge variant="primary">{detail.priorityTier}</Badge>
                <Badge variant="outline">{detail.timeComplexity}</Badge>
                <Badge variant="outline">Space: {detail.spaceComplexity}</Badge>
                {detail.stable !== null && detail.stable !== undefined ? (
                  <Badge variant={detail.stable ? 'primary' : 'warning'}>
                    {detail.stable ? 'Stable' : 'Unstable'}
                  </Badge>
                ) : null}
                <Badge variant={detail.traceSupported ? 'success' : 'outline'}>
                  {detail.traceSupported ? 'Live Trace' : 'Java Reference'}
                </Badge>
              </>
            ) : null}
          </div>
        </div>

        <div className="flex flex-wrap items-end gap-2">
          <div className="w-60">
            <Select
              label="Algorithm / Structure"
              value={selectedSlug}
              onChange={(e) => selectAlgorithm(e.target.value)}
            >
              {groupedCatalogOptions.length === 0 ? (
                <option value={selectedSlug}>{selectedSlug}</option>
              ) : (
                groupedCatalogOptions.map(({ meta, items }) => (
                  <optgroup key={meta.category} label={meta.title}>
                    {items.map((a) => (
                      <option key={a.slug} value={a.slug}>
                        {a.name} ({a.traceSupported ? 'Live' : 'Ref'})
                      </option>
                    ))}
                  </optgroup>
                ))
              )}
            </Select>
          </div>
          {!isDsLabRoute ? (
            <Button
              variant={showCatalogBrowser ? 'primary' : 'outline'}
              size="sm"
              aria-expanded={showCatalogBrowser}
              onClick={() =>
                setCatalogBrowserOverride({
                  routeSlug: slug,
                  isDsLab: isDsLabRoute,
                  open: !showCatalogBrowser,
                })
              }
            >
              <FolderKanban className="h-4 w-4" aria-hidden="true" />
              <span>Browse Categories (14)</span>
            </Button>
          ) : null}
          <Button
            variant="outline"
            size="sm"
            onClick={() =>
              openTutor({
                mode: 'EXPLAIN_ALGORITHM',
                algorithmSlug: selectedSlug,
                codeSnippet: trace?.referenceJavaCode ?? detail?.referenceJavaCode,
                contextLabel: `Visualizer: ${detail?.name ?? selectedSlug}`,
              })
            }
          >
            <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
            <span>Ask AI Tutor</span>
          </Button>
          <Button
            variant="outline"
            size="sm"
            aria-label="Keyboard shortcuts"
            aria-expanded={showShortcuts}
            onClick={() => setShowShortcuts((s) => !s)}
          >
            <HelpCircle className="h-4 w-4" aria-hidden="true" />
            <span className="sr-only">Shortcuts</span>
          </Button>
        </div>
      </div>

      {showShortcuts ? (
        <Alert variant="info" title="Keyboard Shortcuts">
          Space: Play / Pause • ArrowRight: Next step • ArrowLeft: Previous step • Home: First step
          • End: Last step
        </Alert>
      ) : null}

      {error ? <Alert variant="destructive">{error}</Alert> : null}

      {!isDsLabRoute && showCatalogBrowser ? (
        <AlgorithmCatalogBrowser
          catalog={catalog}
          selectedSlug={selectedSlug}
          onSelect={(nextSlug) => selectAlgorithm(nextSlug, true)}
        />
      ) : null}

      {isReferenceOnly && detail ? (
        <div className="grid gap-4 lg:grid-cols-12" data-testid="reference-only-view">
          <Card className="lg:col-span-5">
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <Code2 className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
                <span>Algorithm Reference</span>
              </CardTitle>
              <Badge variant="outline">Reference Only</Badge>
            </CardHeader>
            <CardContent className="space-y-4">
              <div>
                <h2 className="text-xs font-semibold tracking-wide text-[var(--muted-foreground)] uppercase">
                  Purpose
                </h2>
                <p className="mt-1 text-sm text-[var(--foreground)]">{detail.description}</p>
              </div>

              <div className="grid grid-cols-2 gap-2 text-xs">
                <div className="rounded border border-[var(--border)] p-2.5">
                  <span className="block text-[var(--muted-foreground)]">Time Complexity</span>
                  <span className="mt-0.5 block font-semibold">{detail.timeComplexity}</span>
                </div>
                <div className="rounded border border-[var(--border)] p-2.5">
                  <span className="block text-[var(--muted-foreground)]">Space Complexity</span>
                  <span className="mt-0.5 block font-semibold">{detail.spaceComplexity}</span>
                </div>
              </div>

              {detail.javaNote ? (
                <Alert variant="info" title="Java Implementation Note">
                  {detail.javaNote}
                </Alert>
              ) : null}

              <Alert variant="info">
                Interactive step-by-step animation is not yet available for this algorithm. Run or
                experiment with the complete Java 21 reference code in the sandbox.
              </Alert>

              <div className="flex flex-wrap gap-2 pt-1">
                <Button
                  size="sm"
                  onClick={() =>
                    navigate('/sandbox', {
                      state: {
                        sourceCode: wrapSnippetForSandbox(detail.name, detail.referenceJavaCode),
                      },
                    })
                  }
                >
                  <PlayCircle className="h-4 w-4" aria-hidden="true" />
                  <span>Try in Java Sandbox</span>
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    openTutor({
                      mode: 'EXPLAIN_ALGORITHM',
                      algorithmSlug: selectedSlug,
                      codeSnippet: detail.referenceJavaCode,
                      contextLabel: `Reference: ${detail.name}`,
                    })
                  }
                >
                  <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
                  <span>Ask AI Tutor</span>
                </Button>
              </div>
            </CardContent>
          </Card>

          <div className="lg:col-span-7">
            <CodeBlock code={detail.referenceJavaCode} title="Reference Java 21 Implementation" />
          </div>
        </div>
      ) : (
        <>
          <Card>
            <CardContent className="flex flex-wrap items-end gap-3 pt-4">
              {isGraphInput ? (
                <>
                  <div className="min-w-[260px] flex-1">
                    <Input
                      label="Graph Edges"
                      value={graphEdgesText}
                      onChange={(e) => setGraphEdgesText(e.target.value)}
                      helperText={
                        selectedSlug === 'dijkstra'
                          ? 'Format: u-v:weight (max 20 vertices, 60 edges)'
                          : 'Format: u-v or u-v:weight (max 20 vertices, 60 edges)'
                      }
                    />
                  </div>
                  <div className="w-28">
                    <Input
                      label="Start Node"
                      type="number"
                      value={graphStartText}
                      onChange={(e) => setGraphStartText(e.target.value)}
                    />
                  </div>
                </>
              ) : hasTextDefault ? (
                <>
                  <div className="min-w-[200px] flex-1">
                    <Input
                      label={isDpStringInput ? 'String A' : 'Text'}
                      value={textInputText}
                      onChange={(e) => setTextInputText(e.target.value)}
                      helperText={`Max ${detail?.maxInputSize ?? (isDpStringInput ? 12 : 64)} characters`}
                    />
                  </div>
                  <div className="min-w-[160px] flex-1">
                    <Input
                      label={isDpStringInput ? 'String B' : 'Pattern'}
                      value={patternInputText}
                      onChange={(e) => setPatternInputText(e.target.value)}
                      helperText={`Max ${isDpStringInput ? (detail?.maxInputSize ?? 12) : 32} characters`}
                    />
                  </div>
                </>
              ) : isScalarOnlyInput ? (
                <div className="w-48">
                  <Input
                    label={selectedSlug === 'n-queens' ? getTargetValueLabel(selectedSlug) : 'N'}
                    type="number"
                    value={targetValueText}
                    onChange={(e) => setTargetValueText(e.target.value)}
                    helperText={`Integer between ${selectedSlug === 'sieve-of-eratosthenes' ? 2 : 1} and ${detail?.maxInputSize ?? 30}`}
                  />
                </div>
              ) : (
                <>
                  <div className="min-w-[220px] flex-1">
                    <Input
                      label={hasValuesDefault ? 'Weights (comma-separated)' : 'Custom Array Input'}
                      value={arrayInputText}
                      onChange={(e) => setArrayInputText(e.target.value)}
                      helperText={
                        hasValuesDefault
                          ? '1–8 positive integer weights (1–50)'
                          : `1–${maxArrayLen} comma-separated integers`
                      }
                    />
                  </div>
                  {hasValuesDefault ? (
                    <div className="min-w-[220px] flex-1">
                      <Input
                        label="Values (comma-separated)"
                        value={valuesInputText}
                        onChange={(e) => setValuesInputText(e.target.value)}
                        helperText="Non-negative integers matching weights"
                      />
                    </div>
                  ) : null}
                  {hasTargetDefault || detail?.category === 'SEARCHING' ? (
                    <div className="w-36">
                      <Input
                        label={getTargetValueLabel(selectedSlug)}
                        type="number"
                        value={targetValueText}
                        onChange={(e) => setTargetValueText(e.target.value)}
                        helperText={selectedSlug === 'zero-one-knapsack' ? '0–15' : undefined}
                      />
                    </div>
                  ) : null}
                </>
              )}

              <Button size="sm" onClick={handleApplyInput}>
                Apply Input
              </Button>
              <Button
                size="sm"
                variant="outline"
                onClick={() => void handleResetTrace(selectedSlug)}
              >
                <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Reset</span>
              </Button>

              {isDsStructure ? (
                <div className="flex flex-wrap items-end gap-2 border-l border-[var(--border)] pl-3">
                  <div className="w-40">
                    <Select
                      label="DS Operation"
                      value={dsOp}
                      onChange={(e) => setDsOp(e.target.value as DsOperation)}
                    >
                      {(DS_OPS_BY_STRUCTURE[selectedSlug] ?? ['PUSH', 'POP']).map((op) => (
                        <option key={op} value={op}>
                          {op}
                        </option>
                      ))}
                    </Select>
                  </div>
                  {!VALUE_LESS_DS_OPS.has(dsOp) ? (
                    <div className="w-24">
                      <Input
                        label="Value"
                        type="number"
                        value={dsValueText}
                        onChange={(e) => setDsValueText(e.target.value)}
                      />
                    </div>
                  ) : null}
                  <Button size="sm" variant="secondary" onClick={handleRunDsOperation}>
                    Execute Op
                  </Button>
                </div>
              ) : null}
            </CardContent>
          </Card>

          <div className="flex gap-2 lg:hidden" role="tablist" aria-label="Workspace panels">
            {(['canvas', 'code', 'vars'] as const).map((tab) => (
              <Button
                key={tab}
                size="sm"
                variant={mobileTab === tab ? 'primary' : 'outline'}
                onClick={() => setMobileTab(tab)}
              >
                {tab === 'canvas' ? 'Canvas' : tab === 'code' ? 'Java Code' : 'Variables'}
              </Button>
            ))}
          </div>

          <div className="grid gap-4 lg:grid-cols-12">
            <Card
              className={`lg:col-span-7 ${mobileTab === 'canvas' ? 'block' : 'hidden lg:block'}`}
            >
              <CardHeader>
                <CardTitle>State Canvas</CardTitle>
                {currentStep ? <Badge variant="accent">{currentStep.operationType}</Badge> : null}
              </CardHeader>
              <CardContent className="space-y-4">
                {renderVisualizationCanvas()}

                <div
                  className="rounded-md border border-[var(--border)] bg-[var(--muted)]/60 p-3 text-sm"
                  aria-live="polite"
                >
                  {currentStep?.explanation ?? 'Select an algorithm or run a trace.'}
                </div>

                <div className="space-y-2 border-t border-[var(--border)] pt-3">
                  <div className="flex items-center gap-3">
                    <input
                      type="range"
                      aria-label="Seek trace step"
                      min={0}
                      max={Math.max(0, totalSteps - 1)}
                      value={stepIndex}
                      disabled={!trace || totalSteps === 0}
                      onChange={(e) => seek(Number(e.target.value))}
                      className="h-2 flex-1 cursor-pointer accent-[var(--primary)]"
                    />
                    <span className="min-w-[84px] text-right text-xs font-medium text-[var(--muted-foreground)] tabular-nums">
                      Step {totalSteps > 0 ? stepIndex + 1 : 0} / {totalSteps}
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-1.5">
                      <Button
                        size="sm"
                        variant="outline"
                        aria-label="First step"
                        disabled={!trace || !canStepBack}
                        onClick={first}
                      >
                        <SkipBack className="h-4 w-4" />
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        aria-label="Previous step"
                        disabled={!trace || !canStepBack}
                        onClick={prev}
                      >
                        <ChevronLeft className="h-4 w-4" />
                      </Button>
                      <Button
                        size="sm"
                        aria-label={isPlaying ? 'Pause playback' : 'Play playback'}
                        disabled={!trace || totalSteps === 0}
                        onClick={togglePlay}
                      >
                        {isPlaying ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />}
                        <span>{isPlaying ? 'Pause' : 'Play'}</span>
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        aria-label="Next step"
                        disabled={!trace || !canStepForward}
                        onClick={next}
                      >
                        <ChevronRight className="h-4 w-4" />
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        aria-label="Last step"
                        disabled={!trace || !canStepForward}
                        onClick={last}
                      >
                        <SkipForward className="h-4 w-4" />
                      </Button>
                    </div>

                    <select
                      aria-label="Playback speed"
                      value={speed}
                      onChange={(e) => setSpeed(Number(e.target.value) as PlaybackSpeed)}
                      className="rounded border border-[var(--border)] bg-[var(--card)] px-2 py-1 text-xs tabular-nums"
                    >
                      {PLAYBACK_SPEEDS.map((multiplier) => (
                        <option key={multiplier} value={multiplier}>
                          {multiplier}x
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              </CardContent>
            </Card>

            <div className="space-y-4 lg:col-span-5">
              <div className={mobileTab === 'code' ? 'block' : 'hidden lg:block'}>
                <CodeBlock
                  code={trace?.referenceJavaCode ?? detail?.referenceJavaCode ?? ''}
                  activeLine={currentStep?.activeLine}
                  title="Synchronized Java 21 Code"
                />
              </div>

              <Card className={mobileTab === 'vars' ? 'block' : 'hidden lg:block'}>
                <CardHeader>
                  <CardTitle>Variable Watch &amp; Metrics</CardTitle>
                </CardHeader>
                <CardContent className="space-y-3 text-xs">
                  <div className="grid grid-cols-3 gap-2 tabular-nums">
                    <div className="rounded border border-[var(--border)] p-2">
                      <span className="block text-[var(--muted-foreground)]">Comparisons</span>
                      <span className="text-sm font-semibold">
                        {currentStep?.metrics?.comparisons ?? 0}
                      </span>
                    </div>
                    <div className="rounded border border-[var(--border)] p-2">
                      <span className="block text-[var(--muted-foreground)]">Swaps</span>
                      <span className="text-sm font-semibold">
                        {currentStep?.metrics?.swaps ?? 0}
                      </span>
                    </div>
                    <div className="rounded border border-[var(--border)] p-2">
                      <span className="block text-[var(--muted-foreground)]">Steps</span>
                      <span className="text-sm font-semibold">
                        {currentStep?.metrics?.steps ?? 0}
                      </span>
                    </div>
                  </div>

                  <div className="rounded border border-[var(--border)] bg-[var(--muted)]/50 p-2.5 font-mono">
                    {currentStep?.variables && Object.keys(currentStep.variables).length > 0 ? (
                      Object.entries(currentStep.variables).map(([k, v]) => (
                        <div key={k} className="flex justify-between gap-2 py-0.5">
                          <span className="text-[var(--muted-foreground)]">{k}</span>
                          <span className="truncate">{JSON.stringify(v)}</span>
                        </div>
                      ))
                    ) : (
                      <span className="text-[var(--muted-foreground)]">
                        No variables at current step.
                      </span>
                    )}
                  </div>
                </CardContent>
              </Card>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
