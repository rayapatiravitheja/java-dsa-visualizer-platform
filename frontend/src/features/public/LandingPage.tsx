import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  BarChart3,
  Bot,
  Code2,
  Cpu,
  PlayCircle,
  Search,
  ShieldCheck,
  Terminal,
} from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { PublicNavbar } from '@/features/public/PublicNavbar';
import { PublicTracePlayground } from '@/features/public/PublicTracePlayground';
import { FALLBACK_SHOWCASE, isValidShowcaseResponse } from '@/features/public/publicShowcaseData';
import {
  ALGORITHM_CATEGORIES,
  getAlgorithmCategoryMeta,
  normalizeAlgorithmCategory,
  sortCatalogItems,
} from '@/features/visualizer/algorithmCategories';
import { apiRequest } from '@/lib/apiClient';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { Input } from '@/shared/ui/FormControls';
import type {
  AlgorithmCategory,
  AlgorithmSummary,
  HealthStatusResponse,
  PublicShowcaseResponse,
} from '@/types/api';

const INITIAL_VISIBLE_LIMIT = 12;

type TraceSupportFilter = 'ALL' | 'LIVE' | 'REFERENCE';

const TRACE_FILTER_OPTIONS: readonly { value: TraceSupportFilter; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'LIVE', label: 'Live Trace Only' },
  { value: 'REFERENCE', label: 'Reference Only' },
];

const CATEGORY_ORDER = new Map<AlgorithmCategory, number>(
  ALGORITHM_CATEGORIES.map((meta, idx) => [meta.category, idx]),
);

function sortByCurriculum(items: AlgorithmSummary[]): AlgorithmSummary[] {
  const byOrder = sortCatalogItems(items);
  return byOrder.sort((a, b) => {
    const catA = CATEGORY_ORDER.get(normalizeAlgorithmCategory(a.category)) ?? 99;
    const catB = CATEGORY_ORDER.get(normalizeAlgorithmCategory(b.category)) ?? 99;
    if (catA !== catB) {
      return catA - catB;
    }
    return 0;
  });
}

export function LandingPage() {
  const { isAuthenticated } = useAuth();
  const [health, setHealth] = useState<'UP' | 'DEGRADED' | 'CHECKING'>('CHECKING');
  const [showcase, setShowcase] = useState<PublicShowcaseResponse>(FALLBACK_SHOWCASE);
  const [activeCategory, setActiveCategory] = useState<'ALL' | AlgorithmCategory>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [traceFilter, setTraceFilter] = useState<TraceSupportFilter>('ALL');
  const [showAllMatches, setShowAllMatches] = useState(false);

  useEffect(() => {
    let active = true;

    apiRequest<HealthStatusResponse>('/api/v1/health', { skipAuth: true, skipRefresh: true })
      .then((res) => {
        if (!active) {
          return;
        }
        if (res?.status === 'UP' || res?.status === 'DEGRADED') {
          setHealth(res.status);
        } else {
          setHealth('DEGRADED');
        }
      })
      .catch(() => {
        if (active) {
          setHealth('DEGRADED');
        }
      });

    apiRequest<PublicShowcaseResponse>('/api/v1/public/showcase', {
      skipAuth: true,
      skipRefresh: true,
    })
      .then((res) => {
        if (active && isValidShowcaseResponse(res)) {
          setShowcase(res);
        }
      })
      .catch(() => {
        // Keep FALLBACK_SHOWCASE seamlessly when offline or unmocked
      });

    return () => {
      active = false;
    };
  }, []);

  const countsByCategory = useMemo(() => {
    const counts = new Map<AlgorithmCategory, number>();
    for (const item of showcase.algorithms) {
      const cat = normalizeAlgorithmCategory(item.category);
      counts.set(cat, (counts.get(cat) ?? 0) + 1);
    }
    return counts;
  }, [showcase.algorithms]);

  const filteredAlgorithms = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const matched = showcase.algorithms.filter((item) => {
      if (traceFilter === 'LIVE' && !item.traceSupported) {
        return false;
      }
      if (traceFilter === 'REFERENCE' && item.traceSupported) {
        return false;
      }
      if (
        activeCategory !== 'ALL' &&
        normalizeAlgorithmCategory(item.category) !== activeCategory
      ) {
        return false;
      }
      if (q.length > 0) {
        const meta = getAlgorithmCategoryMeta(item.category);
        const matchesName = item.name.toLowerCase().includes(q);
        const matchesSlug = item.slug.toLowerCase().includes(q);
        const matchesSub = (item.subCategory ?? '').toLowerCase().includes(q);
        const matchesCat = (meta?.shortTitle ?? '').toLowerCase().includes(q);
        if (!matchesName && !matchesSlug && !matchesSub && !matchesCat) {
          return false;
        }
      }
      return true;
    });
    return sortByCurriculum(matched);
  }, [activeCategory, searchQuery, showcase.algorithms, traceFilter]);

  const visibleAlgorithms = showAllMatches
    ? filteredAlgorithms
    : filteredAlgorithms.slice(0, INITIAL_VISIBLE_LIMIT);

  const telemetryItems = [
    { label: 'Algorithms', value: showcase.totalAlgorithms },
    { label: 'Live Visualizers', value: showcase.liveTraceCount },
    { label: 'Categories', value: showcase.categoryCount },
    { label: 'RAG Docs', value: showcase.ragDocumentCount },
    { label: 'Courses', value: showcase.courseCount },
    { label: 'Challenges', value: showcase.challengeCount },
  ];

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--foreground)]">
      <PublicNavbar healthStatus={health} />

      <main>
        <section
          aria-label="Platform hero and live trace playground"
          className="border-b border-[var(--border)] py-10 sm:py-12"
          style={{
            backgroundImage:
              'linear-gradient(to right, color-mix(in srgb, var(--border) 45%, transparent) 1px, transparent 1px), linear-gradient(to bottom, color-mix(in srgb, var(--border) 45%, transparent) 1px, transparent 1px)',
            backgroundSize: '28px 28px',
          }}
        >
          <div className="mx-auto grid max-w-6xl items-start gap-8 px-4 sm:px-6 lg:grid-cols-12">
            <div className="min-w-0 space-y-6 lg:col-span-5">
              <div className="space-y-4 rounded-xl border border-[var(--border)] bg-[var(--card)]/95 p-6 shadow-xs backdrop-blur">
                <Badge variant="primary" className="font-mono">
                  Java 21 · Spring Boot 3 · React 19
                </Badge>

                <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
                  Interactive Java Data Structures &amp; Algorithms Platform
                </h1>

                <p className="text-sm leading-relaxed text-[var(--muted-foreground)] sm:text-base">
                  Master {showcase.totalAlgorithms} algorithms across {showcase.categoryCount}{' '}
                  categories with {showcase.liveTraceCount} deterministic visualizers, synchronized
                  Java 21 line tracing, a hardened Docker sandbox, and a {showcase.ragDocumentCount}
                  -doc RAG AI tutor.
                </p>

                {isAuthenticated ? (
                  <div className="flex flex-wrap gap-2.5 pt-1">
                    <Link
                      to="/dashboard"
                      className="inline-flex h-10 items-center justify-center gap-2 rounded-md bg-[var(--primary)] px-4 text-sm font-medium text-[var(--primary-foreground)] transition-colors hover:opacity-90"
                    >
                      <span>Open Dashboard</span>
                      <ArrowRight className="h-4 w-4" aria-hidden="true" />
                    </Link>
                    <Link
                      to="/visualizer"
                      className="inline-flex h-10 items-center justify-center gap-2 rounded-md border border-[var(--border)] bg-[var(--background)] px-4 text-sm font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                    >
                      <PlayCircle className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
                      <span>Launch Visualizer</span>
                    </Link>
                    <Link
                      to="/sandbox"
                      className="inline-flex h-10 items-center justify-center gap-2 rounded-md px-3 text-sm font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                    >
                      <Terminal className="h-4 w-4" aria-hidden="true" />
                      <span>Java Sandbox</span>
                    </Link>
                  </div>
                ) : (
                  <div className="flex flex-wrap gap-2.5 pt-1">
                    <Link
                      to="/register"
                      className="inline-flex h-10 items-center justify-center gap-2 rounded-md bg-[var(--primary)] px-4 text-sm font-medium text-[var(--primary-foreground)] transition-colors hover:opacity-90"
                    >
                      <span>Get Started Free</span>
                      <ArrowRight className="h-4 w-4" aria-hidden="true" />
                    </Link>
                    <Link
                      to="/login"
                      className="inline-flex h-10 items-center justify-center rounded-md border border-[var(--border)] bg-[var(--background)] px-4 text-sm font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                    >
                      Sign In
                    </Link>
                    <Link
                      to="/about"
                      className="inline-flex h-10 items-center justify-center rounded-md px-3 text-sm font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                    >
                      Platform Architecture
                    </Link>
                  </div>
                )}
              </div>

              <div
                aria-label="Live platform telemetry"
                className="grid grid-cols-2 gap-2.5 sm:grid-cols-3"
              >
                {telemetryItems.map((metric) => (
                  <div
                    key={metric.label}
                    className="rounded-lg border border-[var(--border)] bg-[var(--card)]/95 px-3.5 py-3 shadow-xs"
                  >
                    <span className="block font-mono text-xl font-bold text-[var(--foreground)] tabular-nums">
                      {metric.value}
                    </span>
                    <span className="mt-0.5 block text-xs text-[var(--muted-foreground)]">
                      {metric.label}
                    </span>
                  </div>
                ))}
              </div>
            </div>

            <div className="min-w-0 lg:col-span-7">
              <PublicTracePlayground />
            </div>
          </div>
        </section>

        <section
          aria-label="Interactive algorithm directory explorer"
          className="mx-auto max-w-6xl px-4 py-12 sm:px-6"
        >
          <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <Badge variant="outline" className="font-mono">
                {showcase.categoryCount}-Category Java 21 Curriculum
              </Badge>
              <h2 className="mt-2 text-2xl font-bold tracking-tight">
                Interactive Algorithm Directory Explorer
              </h2>
              <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                Filter across {showcase.totalAlgorithms} algorithms and data structures, then jump
                directly into the Visualizer or Java 21 Sandbox.
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <div className="relative w-64">
                <Search
                  className="pointer-events-none absolute top-1/2 left-2.5 h-4 w-4 -translate-y-1/2 text-[var(--muted-foreground)]"
                  aria-hidden="true"
                />
                <Input
                  aria-label="Search platform algorithms"
                  label=""
                  placeholder="Search algorithms..."
                  value={searchQuery}
                  onChange={(e) => {
                    setSearchQuery(e.target.value);
                    setShowAllMatches(false);
                  }}
                  className="pl-8"
                />
              </div>

              <div
                role="group"
                aria-label="Filter by trace availability"
                className="inline-flex overflow-hidden rounded-md border border-[var(--border)] bg-[var(--card)]"
              >
                {TRACE_FILTER_OPTIONS.map((option, idx) => {
                  const isPressed = traceFilter === option.value;
                  return (
                    <button
                      key={option.value}
                      type="button"
                      aria-pressed={isPressed}
                      onClick={() => {
                        setTraceFilter(option.value);
                        setShowAllMatches(false);
                      }}
                      className={`cursor-pointer px-3 py-1.5 text-xs font-medium transition-colors ${
                        idx > 0 ? 'border-l border-[var(--border)]' : ''
                      } ${
                        isPressed
                          ? 'bg-[var(--primary)] text-[var(--primary-foreground)]'
                          : 'text-[var(--foreground)] hover:bg-[var(--muted)]'
                      }`}
                    >
                      {option.label}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          <div
            role="tablist"
            aria-label="Algorithm categories"
            className="mt-5 flex flex-wrap gap-1.5"
          >
            <button
              type="button"
              role="tab"
              aria-selected={activeCategory === 'ALL'}
              onClick={() => {
                setActiveCategory('ALL');
                setShowAllMatches(false);
              }}
              className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium tabular-nums transition-colors ${
                activeCategory === 'ALL'
                  ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--primary-foreground)]'
                  : 'border-[var(--border)] bg-[var(--card)] text-[var(--foreground)] hover:bg-[var(--muted)]'
              }`}
            >
              All ({showcase.algorithms.length})
            </button>

            {ALGORITHM_CATEGORIES.map((meta) => {
              const count = countsByCategory.get(meta.category) ?? 0;
              const isSelected = activeCategory === meta.category;
              return (
                <button
                  key={meta.category}
                  type="button"
                  role="tab"
                  aria-selected={isSelected}
                  onClick={() => {
                    setActiveCategory(meta.category);
                    setShowAllMatches(false);
                  }}
                  className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium tabular-nums transition-colors ${
                    isSelected
                      ? 'border-[var(--primary)] bg-[var(--primary)] text-[var(--primary-foreground)]'
                      : 'border-[var(--border)] bg-[var(--card)] text-[var(--foreground)] hover:bg-[var(--muted)]'
                  }`}
                >
                  {meta.shortTitle} ({count})
                </button>
              );
            })}
          </div>

          {filteredAlgorithms.length === 0 ? (
            <Card className="mt-6">
              <CardContent className="flex flex-col items-center justify-center gap-3 py-10 text-center">
                <p className="text-sm text-[var(--muted-foreground)]">
                  No algorithms match your current filters.
                </p>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => {
                    setActiveCategory('ALL');
                    setSearchQuery('');
                    setTraceFilter('ALL');
                    setShowAllMatches(false);
                  }}
                >
                  Reset Filters
                </Button>
              </CardContent>
            </Card>
          ) : (
            <>
              <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                {visibleAlgorithms.map((alg) => {
                  const categoryMeta = getAlgorithmCategoryMeta(alg.category);
                  return (
                    <Card key={alg.slug} className="flex flex-col justify-between">
                      <CardHeader className="pb-2">
                        <div className="min-w-0">
                          <CardTitle className="truncate text-sm">{alg.name}</CardTitle>
                          <p className="mt-0.5 text-xs text-[var(--muted-foreground)]">
                            {alg.subCategory ?? categoryMeta?.shortTitle ?? alg.category}
                          </p>
                        </div>
                        <Badge
                          variant={alg.traceSupported ? 'success' : 'outline'}
                          className="shrink-0"
                        >
                          {alg.traceSupported ? 'Live Trace' : 'Java Reference'}
                        </Badge>
                      </CardHeader>

                      <CardContent className="flex flex-col justify-between gap-3 pt-1">
                        <div className="space-y-1.5">
                          <div className="rounded-md border border-[var(--border)] bg-[var(--muted)]/50 px-2.5 py-1.5 font-mono text-xs text-[var(--foreground)]">
                            Time: {alg.timeComplexity}
                          </div>
                          <div className="flex flex-wrap items-center gap-1.5">
                            <Badge variant="outline" className="font-mono text-[11px]">
                              Space: {alg.spaceComplexity}
                            </Badge>
                            {alg.stable !== null ? (
                              <Badge variant={alg.stable ? 'primary' : 'outline'}>
                                {alg.stable ? 'Stable' : 'Unstable'}
                              </Badge>
                            ) : null}
                          </div>
                        </div>

                        <div className="flex flex-wrap items-center gap-2">
                          <Link
                            to={`/visualizer/${alg.slug}`}
                            className="inline-flex h-8 items-center gap-1.5 rounded-md bg-[var(--primary)] px-3 text-xs font-medium text-[var(--primary-foreground)] transition-colors hover:opacity-90"
                          >
                            <PlayCircle className="h-3.5 w-3.5" aria-hidden="true" />
                            <span>Visualize</span>
                          </Link>
                          <Link
                            to="/sandbox"
                            className="inline-flex h-8 items-center gap-1.5 rounded-md border border-[var(--border)] bg-[var(--background)] px-3 text-xs font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                          >
                            <Code2 className="h-3.5 w-3.5" aria-hidden="true" />
                            <span>Explore Sandbox</span>
                          </Link>
                        </div>
                      </CardContent>
                    </Card>
                  );
                })}
              </div>

              {filteredAlgorithms.length > INITIAL_VISIBLE_LIMIT ? (
                <div className="mt-6 flex justify-center">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setShowAllMatches((prev) => !prev)}
                  >
                    {showAllMatches
                      ? 'Show fewer algorithms'
                      : `Show all ${filteredAlgorithms.length} matches`}
                  </Button>
                </div>
              ) : null}
            </>
          )}
        </section>

        <section
          aria-label="Platform capabilities workflow"
          className="border-t border-[var(--border)] bg-[var(--muted)]/35 py-12"
        >
          <div className="mx-auto grid max-w-6xl gap-4 px-4 sm:px-6 md:grid-cols-2 lg:grid-cols-4">
            <Card>
              <CardHeader>
                <Cpu className="h-5 w-5 text-[var(--primary)]" aria-hidden="true" />
              </CardHeader>
              <CardContent className="space-y-3">
                <div>
                  <h2 className="font-semibold">Visualization Engine</h2>
                  <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                    Synchronized TraceEvent playback paired line-by-line with Java 21 code.
                  </p>
                </div>
                <Link
                  to="/visualizer"
                  className="inline-flex items-center gap-1 text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  <span>Open Visualizer</span>
                  <ArrowRight className="h-3 w-3" aria-hidden="true" />
                </Link>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <ShieldCheck className="h-5 w-5 text-[var(--success)]" aria-hidden="true" />
              </CardHeader>
              <CardContent className="space-y-3">
                <div>
                  <h2 className="font-semibold">Isolated Java Sandbox</h2>
                  <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                    Non-root, network-disabled, seccomp-confined Docker container execution.
                  </p>
                </div>
                <Link
                  to="/sandbox"
                  className="inline-flex items-center gap-1 text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  <span>Launch Sandbox</span>
                  <ArrowRight className="h-3 w-3" aria-hidden="true" />
                </Link>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <Bot className="h-5 w-5 text-[var(--accent)]" aria-hidden="true" />
              </CardHeader>
              <CardContent className="space-y-3">
                <div>
                  <h2 className="font-semibold">Context-Aware AI Tutor</h2>
                  <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                    RAG-grounded Socratic hints with Redis caching, quotas, and deterministic
                    fallback.
                  </p>
                </div>
                <Link
                  to="/courses"
                  className="inline-flex items-center gap-1 text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  <span>Explore Courses</span>
                  <ArrowRight className="h-3 w-3" aria-hidden="true" />
                </Link>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <BarChart3 className="h-5 w-5 text-[var(--warning)]" aria-hidden="true" />
              </CardHeader>
              <CardContent className="space-y-3">
                <div>
                  <h2 className="font-semibold">Mastery Analytics</h2>
                  <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                    Weighted topic mastery across lessons, coding challenges, and MCQ assessments.
                  </p>
                </div>
                <Link
                  to="/analytics"
                  className="inline-flex items-center gap-1 text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  <span>View Analytics</span>
                  <ArrowRight className="h-3 w-3" aria-hidden="true" />
                </Link>
              </CardContent>
            </Card>
          </div>
        </section>
      </main>
    </div>
  );
}
