import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BarChart3, Bot, Code2, Cpu, ShieldCheck, Sun, Moon } from 'lucide-react';
import { apiRequest } from '@/lib/apiClient';
import { useTheme } from '@/shared/theme/themeContextValue';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import type { HealthStatusResponse } from '@/types/api';

const PREVIEW_ARRAY = [5, 1, 4, 2, 8];

export function LandingPage() {
  const { resolvedTheme, toggleTheme } = useTheme();
  const [health, setHealth] = useState<'UP' | 'DEGRADED' | 'CHECKING'>('CHECKING');
  const [activePair, setActivePair] = useState<[number, number]>([0, 1]);

  useEffect(() => {
    let active = true;
    apiRequest<HealthStatusResponse>('/api/v1/health', { skipAuth: true, skipRefresh: true })
      .then((res) => {
        if (active) {
          setHealth(res.status);
        }
      })
      .catch(() => {
        if (active) {
          setHealth('DEGRADED');
        }
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    const timer = setInterval(() => {
      setActivePair(([a]) => {
        const next = (a + 1) % (PREVIEW_ARRAY.length - 1);
        return [next, next + 1];
      });
    }, 1200);
    return () => clearInterval(timer);
  }, []);

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--foreground)]">
      <header className="border-b border-[var(--border)] bg-[var(--card)] px-6 py-3.5">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <Code2 className="h-5 w-5 text-[var(--primary)]" aria-hidden="true" />
            <span>AlgoViz Java</span>
          </Link>
          <nav aria-label="Public navigation" className="flex items-center gap-3">
            <Badge
              variant={health === 'UP' ? 'success' : health === 'DEGRADED' ? 'warning' : 'outline'}
            >
              API: {health}
            </Badge>
            <Link
              to="/about"
              className="text-sm text-[var(--muted-foreground)] hover:text-[var(--foreground)]"
            >
              Architecture
            </Link>
            <Link to="/login" className="text-sm font-medium hover:text-[var(--primary)]">
              Sign In
            </Link>
            <Button
              variant="outline"
              size="sm"
              onClick={toggleTheme}
              aria-label="Toggle color theme"
            >
              {resolvedTheme === 'DARK' ? (
                <>
                  <Sun className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Light Theme</span>
                </>
              ) : (
                <>
                  <Moon className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Dark Theme</span>
                </>
              )}
            </Button>
          </nav>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-12">
        <section className="grid items-center gap-10 lg:grid-cols-2">
          <div>
            <Badge variant="primary">Java 21 · Spring Boot 3 · React 19</Badge>
            <h1 className="mt-4 text-3xl font-bold tracking-tight sm:text-4xl">
              Interactive Java Data Structures &amp; Algorithms Platform
            </h1>
            <p className="mt-4 text-base leading-relaxed text-[var(--muted-foreground)]">
              Learn Java DSA through deterministic step-by-step trace animations, synchronized Java
              21 source highlighting, a hardened Docker execution sandbox, and a RAG-grounded AI
              tutor.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <Link to="/register">
                <Button size="lg">Get Started Free</Button>
              </Link>
              <Link to="/login">
                <Button variant="outline" size="lg">
                  Sign In
                </Button>
              </Link>
              <Link to="/about">
                <Button variant="ghost" size="lg">
                  Platform Architecture
                </Button>
              </Link>
            </div>
          </div>

          <Card>
            <CardHeader>
              <div>
                <CardTitle>Live Bubble Sort Trace Preview</CardTitle>
                <p className="mt-1 text-xs text-[var(--muted-foreground)]">
                  Comparing indices {activePair[0]} and {activePair[1]}
                </p>
              </div>
              <Badge variant="warning">COMPARE</Badge>
            </CardHeader>
            <CardContent>
              <div className="flex h-40 items-end justify-center gap-3 rounded-lg bg-[var(--muted)] p-4">
                {PREVIEW_ARRAY.map((val, idx) => {
                  const isComparing = idx === activePair[0] || idx === activePair[1];
                  return (
                    <div key={idx} className="flex flex-1 flex-col items-center gap-1.5">
                      <span className="text-xs font-medium tabular-nums">{val}</span>
                      <div
                        className="w-full rounded-t-md transition-all"
                        style={{
                          height: `${val * 12}px`,
                          backgroundColor: isComparing ? 'var(--viz-compare)' : 'var(--primary)',
                        }}
                      />
                      <span className="font-mono text-[11px] text-[var(--muted-foreground)]">
                        [{idx}]
                      </span>
                    </div>
                  );
                })}
              </div>
            </CardContent>
          </Card>
        </section>

        <section className="mt-12 grid gap-4 md:grid-cols-2 lg:grid-cols-4">
          <Card>
            <CardHeader>
              <Cpu className="h-5 w-5 text-[var(--primary)]" aria-hidden="true" />
            </CardHeader>
            <CardContent>
              <h2 className="font-semibold">Visualization Engine</h2>
              <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                Synchronized TraceEvent playback paired line-by-line with Java 21 code.
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <ShieldCheck className="h-5 w-5 text-[var(--success)]" aria-hidden="true" />
            </CardHeader>
            <CardContent>
              <h2 className="font-semibold">Isolated Java Sandbox</h2>
              <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                Non-root, network-disabled, seccomp-confined Docker container execution.
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <Bot className="h-5 w-5 text-[var(--accent)]" aria-hidden="true" />
            </CardHeader>
            <CardContent>
              <h2 className="font-semibold">Context-Aware AI Tutor</h2>
              <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                RAG-grounded Socratic hints with Redis caching, quotas, and deterministic fallback.
              </p>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <BarChart3 className="h-5 w-5 text-[var(--warning)]" aria-hidden="true" />
            </CardHeader>
            <CardContent>
              <h2 className="font-semibold">Mastery Analytics</h2>
              <p className="mt-1 text-sm text-[var(--muted-foreground)]">
                Weighted topic mastery across lessons, coding challenges, and MCQ assessments.
              </p>
            </CardContent>
          </Card>
        </section>
      </main>
    </div>
  );
}
