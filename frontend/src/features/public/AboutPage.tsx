import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  BookOpen,
  CheckCircle2,
  Cpu,
  Layers,
  Lock,
  PlayCircle,
  ShieldAlert,
  ShieldCheck,
  Terminal,
} from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { PublicNavbar } from '@/features/public/PublicNavbar';
import {
  buildArchitectureStages,
  SANDBOX_THREAT_SCENARIOS,
  type ArchitectureStageId,
  type ThreatScenarioId,
} from '@/features/public/aboutArchitectureData';
import { FALLBACK_SHOWCASE, isValidShowcaseResponse } from '@/features/public/publicShowcaseData';
import {
  ALGORITHM_CATEGORIES,
  normalizeAlgorithmCategory,
} from '@/features/visualizer/algorithmCategories';
import { apiRequest } from '@/lib/apiClient';
import { Badge } from '@/shared/ui/Badge';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import type { AlgorithmCategory, CourseDifficulty, PublicShowcaseResponse } from '@/types/api';

function getDifficultyBadgeVariant(difficulty: CourseDifficulty) {
  switch (difficulty) {
    case 'BEGINNER':
      return 'success';
    case 'INTERMEDIATE':
      return 'primary';
    case 'ADVANCED':
      return 'accent';
    default:
      return 'outline';
  }
}

export function AboutPage() {
  const { isAuthenticated } = useAuth();
  const [showcase, setShowcase] = useState<PublicShowcaseResponse>(FALLBACK_SHOWCASE);
  const [activeStageId, setActiveStageId] = useState<ArchitectureStageId>('frontend');
  const [activeThreatId, setActiveThreatId] = useState<ThreatScenarioId>('system-exit');

  useEffect(() => {
    let active = true;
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

  const stages = useMemo(() => buildArchitectureStages(showcase), [showcase]);
  const activeStage = stages.find((stage) => stage.id === activeStageId) ?? stages[0];
  const activeThreat =
    SANDBOX_THREAT_SCENARIOS.find((threat) => threat.id === activeThreatId) ??
    SANDBOX_THREAT_SCENARIOS[0];

  const categoryCounts = useMemo(() => {
    const counts = new Map<AlgorithmCategory, number>();
    for (const alg of showcase.algorithms) {
      const cat = normalizeAlgorithmCategory(alg.category);
      counts.set(cat, (counts.get(cat) ?? 0) + 1);
    }
    return counts;
  }, [showcase.algorithms]);

  const blueprintStats = [
    { label: 'Algorithms', value: showcase.totalAlgorithms },
    { label: 'Live Traces', value: showcase.liveTraceCount },
    { label: 'Categories', value: showcase.categoryCount },
    { label: 'Courses', value: showcase.courseCount },
    { label: 'Challenges', value: showcase.challengeCount },
    { label: 'RAG Docs', value: showcase.ragDocumentCount },
  ];

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--foreground)]">
      <PublicNavbar />

      <main>
        <section
          aria-label="Architecture blueprint header"
          className="border-b border-[var(--border)] py-10 sm:py-12"
          style={{
            backgroundImage:
              'linear-gradient(to right, color-mix(in srgb, var(--border) 45%, transparent) 1px, transparent 1px), linear-gradient(to bottom, color-mix(in srgb, var(--border) 45%, transparent) 1px, transparent 1px)',
            backgroundSize: '28px 28px',
          }}
        >
          <div className="mx-auto max-w-6xl px-4 sm:px-6">
            <div className="grid items-start gap-6 rounded-xl border border-[var(--border)] bg-[var(--card)]/95 p-6 shadow-xs backdrop-blur lg:grid-cols-12">
              <div className="min-w-0 space-y-4 lg:col-span-7">
                <Badge variant="primary" className="font-mono">
                  Compiler-Trace Blueprint · 4-Tier Isolation
                </Badge>

                <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
                  AlgoViz Java Architecture
                </h1>

                <p className="text-sm leading-relaxed text-[var(--muted-foreground)] sm:text-base">
                  A modular monolith built for safe Java 21 execution, deterministic step-by-step
                  visualization across {showcase.totalAlgorithms} algorithms, and{' '}
                  {showcase.ragDocumentCount}-document RAG tutoring backed by Redis caching and
                  strict RBAC boundaries.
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
                      to="/courses"
                      className="inline-flex h-10 items-center justify-center gap-2 rounded-md border border-[var(--border)] bg-[var(--background)] px-4 text-sm font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                    >
                      <BookOpen className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
                      <span>Explore Courses</span>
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
                      to="/"
                      className="inline-flex h-10 items-center justify-center rounded-md border border-[var(--border)] bg-[var(--background)] px-4 text-sm font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                    >
                      Back to Interactive Home
                    </Link>
                  </div>
                )}
              </div>

              <div
                aria-label="Architecture showcase metrics"
                className="grid grid-cols-2 gap-2.5 sm:grid-cols-3 lg:col-span-5"
              >
                {blueprintStats.map((stat) => (
                  <div
                    key={stat.label}
                    className="rounded-lg border border-[var(--border)] bg-[var(--background)]/90 px-3.5 py-3"
                  >
                    <span className="block font-mono text-xl font-bold text-[var(--foreground)] tabular-nums">
                      {stat.value}
                    </span>
                    <span className="mt-0.5 block text-xs text-[var(--muted-foreground)]">
                      {stat.label}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </section>

        <section
          aria-label="Interactive architecture pipeline explorer"
          className="mx-auto max-w-6xl px-4 py-10 sm:px-6"
        >
          <div className="space-y-1.5">
            <Badge variant="outline" className="font-mono">
              Module 01 · System Boundaries
            </Badge>
            <h2 className="text-2xl font-bold tracking-tight">
              4-Stage Architecture Pipeline Explorer
            </h2>
            <p className="text-sm text-[var(--muted-foreground)]">
              Select any runtime layer to inspect request flow, enforced invariants, live showcase
              telemetry ties, and package boundaries.
            </p>
          </div>

          <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {stages.map((stage) => {
              const isSelected = stage.id === activeStage.id;
              return (
                <button
                  key={stage.id}
                  type="button"
                  aria-pressed={isSelected}
                  onClick={() => setActiveStageId(stage.id)}
                  className={`flex cursor-pointer flex-col items-start rounded-lg border p-4 text-left transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[var(--primary)] ${
                    isSelected
                      ? 'border-[var(--primary)] bg-[var(--primary)]/10 shadow-xs'
                      : 'border-[var(--border)] bg-[var(--card)] hover:bg-[var(--muted)]/60'
                  }`}
                >
                  <div className="flex w-full items-center justify-between gap-2">
                    <span className="font-mono text-xs font-semibold text-[var(--primary)]">
                      STAGE {stage.stepNumber}
                    </span>
                    <Badge variant={isSelected ? 'primary' : 'outline'}>{stage.badge}</Badge>
                  </div>
                  <span className="mt-2 text-sm font-semibold text-[var(--foreground)]">
                    {stage.title}
                  </span>
                  <span className="mt-1 line-clamp-2 text-xs text-[var(--muted-foreground)]">
                    {stage.subtitle}
                  </span>
                </button>
              );
            })}
          </div>

          <Card className="mt-5" data-testid="architecture-stage-inspector">
            <CardHeader className="flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <Badge variant="primary" className="font-mono">
                    Stage {activeStage.stepNumber}
                  </Badge>
                  <Badge variant="outline">{activeStage.badge}</Badge>
                </div>
                <CardTitle className="text-xl">{activeStage.title}</CardTitle>
                <p className="text-sm text-[var(--muted-foreground)]">{activeStage.subtitle}</p>
              </div>

              <div className="flex flex-wrap gap-2">
                {activeStage.metricTies.map((tie) => (
                  <div
                    key={tie.label}
                    className="rounded-md border border-[var(--border)] bg-[var(--muted)]/50 px-3 py-1.5"
                  >
                    <span className="block font-mono text-sm font-bold text-[var(--foreground)] tabular-nums">
                      {tie.value}
                    </span>
                    <span className="block text-[11px] text-[var(--muted-foreground)]">
                      {tie.label}
                    </span>
                  </div>
                ))}
              </div>
            </CardHeader>

            <CardContent className="grid gap-6 border-t border-[var(--border)] pt-5 lg:grid-cols-3">
              <div className="min-w-0 space-y-2.5 break-words">
                <h3 className="flex items-center gap-2 text-sm font-semibold">
                  <Cpu className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
                  <span>Architectural Flow</span>
                </h3>
                <ol className="space-y-2 text-xs leading-relaxed text-[var(--muted-foreground)]">
                  {activeStage.flow.map((step, idx) => (
                    <li key={step} className="flex gap-2">
                      <span className="font-mono font-semibold text-[var(--primary)]">
                        {idx + 1}.
                      </span>
                      <span>{step}</span>
                    </li>
                  ))}
                </ol>
              </div>

              <div className="min-w-0 space-y-2.5 break-words">
                <h3 className="flex items-center gap-2 text-sm font-semibold">
                  <ShieldCheck className="h-4 w-4 text-[var(--success)]" aria-hidden="true" />
                  <span>Enforced Guarantees</span>
                </h3>
                <ul className="space-y-2 text-xs leading-relaxed text-[var(--muted-foreground)]">
                  {activeStage.guarantees.map((item) => (
                    <li key={item} className="flex items-start gap-2">
                      <CheckCircle2
                        className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--success)]"
                        aria-hidden="true"
                      />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </div>

              <div className="min-w-0 space-y-2.5 break-words">
                <h3 className="flex items-center gap-2 text-sm font-semibold">
                  <Layers className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
                  <span>Module Boundaries</span>
                </h3>
                <ul className="space-y-2 text-xs leading-relaxed text-[var(--muted-foreground)]">
                  {activeStage.boundaries.map((boundary) => (
                    <li
                      key={boundary}
                      className="rounded-md border border-[var(--border)] bg-[var(--muted)]/40 px-2.5 py-2 font-mono text-[11px] text-[var(--foreground)]"
                    >
                      {boundary}
                    </li>
                  ))}
                </ul>
              </div>
            </CardContent>
          </Card>
        </section>

        <section
          aria-label="Sandbox threat defense simulator"
          className="border-y border-[var(--border)] bg-[var(--muted)]/30 py-10"
        >
          <div className="mx-auto max-w-6xl px-4 sm:px-6">
            <div className="space-y-1.5">
              <Badge variant="outline" className="font-mono">
                Module 02 · Container Containment
              </Badge>
              <h2 className="text-2xl font-bold tracking-tight">
                Sandbox Threat Defense Simulator
              </h2>
              <p className="text-sm text-[var(--muted-foreground)]">
                Inspect how untrusted Java 21 submissions are contained inside ephemeral{' '}
                <code>algoviz-sbx-*</code> containers and graded by{' '}
                <code>TrustedChallengeEvaluator</code>.
              </p>
            </div>

            <div className="mt-5 grid gap-6 lg:grid-cols-12">
              <div className="flex flex-col gap-2 lg:col-span-4">
                {SANDBOX_THREAT_SCENARIOS.map((threat) => {
                  const isSelected = threat.id === activeThreat.id;
                  return (
                    <button
                      key={threat.id}
                      type="button"
                      aria-pressed={isSelected}
                      onClick={() => setActiveThreatId(threat.id)}
                      className={`flex cursor-pointer items-center justify-between gap-3 rounded-lg border px-3.5 py-3 text-left transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[var(--primary)] ${
                        isSelected
                          ? 'border-[var(--primary)] bg-[var(--primary)]/10'
                          : 'border-[var(--border)] bg-[var(--card)] hover:bg-[var(--muted)]'
                      }`}
                    >
                      <div className="min-w-0">
                        <span className="block text-sm font-semibold text-[var(--foreground)]">
                          {threat.label}
                        </span>
                        <span className="mt-0.5 block text-xs text-[var(--muted-foreground)]">
                          {threat.attackVector}
                        </span>
                      </div>
                      <Badge
                        variant={threat.badgeVariant}
                        className="shrink-0 font-mono text-[11px]"
                      >
                        {threat.verdict}
                      </Badge>
                    </button>
                  );
                })}
              </div>

              <Card className="min-w-0 lg:col-span-8" data-testid="sandbox-threat-inspector">
                <CardHeader className="flex-wrap items-center justify-between gap-3">
                  <div className="flex items-center gap-2">
                    <ShieldAlert className="h-5 w-5 text-[var(--destructive)]" aria-hidden="true" />
                    <div>
                      <CardTitle>{activeThreat.label}</CardTitle>
                      <p className="text-xs text-[var(--muted-foreground)]">
                        Attack Vector: {activeThreat.attackVector}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <span className="text-xs font-medium text-[var(--muted-foreground)]">
                      Expected Verdict:
                    </span>
                    <Badge variant={activeThreat.badgeVariant} className="font-mono">
                      {activeThreat.verdict}
                    </Badge>
                  </div>
                </CardHeader>

                <CardContent className="space-y-4">
                  <div>
                    <div className="mb-1.5 flex items-center gap-1.5 text-xs font-semibold text-[var(--muted-foreground)]">
                      <Terminal className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Simulated Untrusted Java 21 Payload</span>
                    </div>
                    <pre className="overflow-x-auto rounded-lg border border-[var(--border)] bg-[var(--background)] p-3.5 font-mono text-xs leading-relaxed text-[var(--foreground)]">
                      <code>{activeThreat.code}</code>
                    </pre>
                  </div>

                  <div>
                    <div className="mb-1.5 flex items-center gap-1.5 text-xs font-semibold text-[var(--muted-foreground)]">
                      <Lock className="h-3.5 w-3.5 text-[var(--success)]" aria-hidden="true" />
                      <span>Enforced Docker / JVM Controls</span>
                    </div>
                    <div className="flex flex-wrap gap-1.5">
                      {activeThreat.defenseFlags.map((flag) => (
                        <Badge key={flag} variant="outline" className="font-mono text-[11px]">
                          {flag}
                        </Badge>
                      ))}
                    </div>
                  </div>

                  <p className="rounded-md border border-[var(--border)] bg-[var(--muted)]/50 p-3 text-xs leading-relaxed text-[var(--foreground)]">
                    {activeThreat.explanation}
                  </p>
                </CardContent>
              </Card>
            </div>
          </div>
        </section>

        <section
          aria-label="Curriculum progression explorer"
          className="mx-auto max-w-6xl px-4 py-10 sm:px-6"
        >
          <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
            <div className="space-y-1.5">
              <Badge variant="outline" className="font-mono">
                Module 03 · {showcase.courseCount} Courses &amp; {showcase.categoryCount} Categories
              </Badge>
              <h2 className="text-2xl font-bold tracking-tight">
                Live Course &amp; Category Progression
              </h2>
              <p className="text-sm text-[var(--muted-foreground)]">
                Structured Java 21 learning tracks spanning {showcase.lessonCount} lessons,{' '}
                {showcase.challengeCount} sandboxed coding challenges, and{' '}
                {showcase.totalAlgorithms} algorithms.
              </p>
            </div>

            <div className="flex flex-wrap gap-2">
              <Link
                to="/courses"
                className="inline-flex h-9 items-center gap-1.5 rounded-md bg-[var(--primary)] px-3.5 text-xs font-medium text-[var(--primary-foreground)] transition-colors hover:opacity-90"
              >
                <BookOpen className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Browse Courses</span>
              </Link>
              <Link
                to="/challenges"
                className="inline-flex h-9 items-center gap-1.5 rounded-md border border-[var(--border)] bg-[var(--card)] px-3.5 text-xs font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
              >
                <Terminal className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Coding Challenges</span>
              </Link>
              <Link
                to="/visualizer"
                className="inline-flex h-9 items-center gap-1.5 rounded-md border border-[var(--border)] bg-[var(--card)] px-3.5 text-xs font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
              >
                <PlayCircle className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Visualizer</span>
              </Link>
            </div>
          </div>

          <div className="mt-6 grid gap-4 md:grid-cols-3">
            {showcase.courses.map((course) => (
              <Card key={course.slug} className="flex flex-col justify-between">
                <CardHeader className="pb-2">
                  <div className="min-w-0">
                    <CardTitle className="text-base">{course.title}</CardTitle>
                  </div>
                  <Badge
                    variant={getDifficultyBadgeVariant(course.difficulty)}
                    className="shrink-0"
                  >
                    {course.difficulty}
                  </Badge>
                </CardHeader>
                <CardContent className="flex flex-1 flex-col justify-between gap-4 pt-1">
                  <p className="text-xs leading-relaxed text-[var(--muted-foreground)]">
                    {course.description}
                  </p>
                  <div className="flex items-center justify-between border-t border-[var(--border)] pt-3 font-mono text-xs text-[var(--foreground)]">
                    <span>{course.topicCount} Topics</span>
                    <span>{course.lessonCount} Lessons</span>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>

          <div className="mt-6 rounded-xl border border-[var(--border)] bg-[var(--card)] p-5">
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
              <h3 className="text-sm font-semibold">14-Category Algorithm Curriculum Coverage</h3>
              <span className="font-mono text-xs text-[var(--muted-foreground)]">
                {showcase.totalAlgorithms} total algorithms · {showcase.liveTraceCount} live traces
              </span>
            </div>
            <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-7">
              {ALGORITHM_CATEGORIES.map((meta) => {
                const count = categoryCounts.get(meta.category) ?? 0;
                return (
                  <div
                    key={meta.category}
                    className="rounded-lg border border-[var(--border)] bg-[var(--background)] px-3 py-2"
                  >
                    <div className="flex items-center justify-between gap-1 font-mono text-[11px] text-[var(--primary)]">
                      <span>#{String(meta.number).padStart(2, '0')}</span>
                      {count > 0 ? (
                        <span className="text-[var(--muted-foreground)]">{count}</span>
                      ) : null}
                    </div>
                    <span className="mt-1 block text-xs font-medium text-[var(--foreground)]">
                      {meta.shortTitle}
                    </span>
                  </div>
                );
              })}
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}
