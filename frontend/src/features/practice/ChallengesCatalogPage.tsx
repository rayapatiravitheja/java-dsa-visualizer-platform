import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import type { ChallengeDifficulty, ChallengeSummary, PagedResponse } from '@/types/api';

const DIFFICULTIES: Array<'ALL' | ChallengeDifficulty> = ['ALL', 'EASY', 'MEDIUM', 'HARD'];

export function ChallengesCatalogPage() {
  const [searchParams] = useSearchParams();
  const topicSlug = searchParams.get('topicSlug') ?? '';
  const [difficulty, setDifficulty] = useState<'ALL' | ChallengeDifficulty>('ALL');
  const [challenges, setChallenges] = useState<ChallengeSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const params = new URLSearchParams({ page: '0', size: '30' });
    if (topicSlug) {
      params.set('topicSlug', topicSlug);
    }
    if (difficulty !== 'ALL') {
      params.set('difficulty', difficulty);
    }
    apiRequest<PagedResponse<ChallengeSummary>>(`/api/v1/challenges?${params.toString()}`)
      .then((res) => {
        if (active) {
          setChallenges(res.items);
          setError(null);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load challenges.');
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
  }, [difficulty, topicSlug]);

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Java Coding Challenges</h1>
          <p className="text-sm text-[var(--muted-foreground)]">
            Implement Java 21 solutions evaluated in the isolated sandbox against public and hidden
            tests.
          </p>
        </div>

        <div
          className="flex flex-wrap gap-2"
          role="group"
          aria-label="Filter challenges by difficulty"
        >
          {DIFFICULTIES.map((d) => (
            <Button
              key={d}
              size="sm"
              variant={difficulty === d ? 'primary' : 'outline'}
              onClick={() => {
                setLoading(true);
                setDifficulty(d);
              }}
            >
              {d}
            </Button>
          ))}
        </div>
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}

      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-16 animate-pulse rounded-lg bg-[var(--muted)]" />
          ))}
        </div>
      ) : challenges.length === 0 ? (
        <Card>
          <CardContent className="py-8 text-center text-sm text-[var(--muted-foreground)]">
            No published challenges found.
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {challenges.map((ch) => (
            <Card key={ch.id}>
              <CardHeader>
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <CardTitle>{ch.title}</CardTitle>
                    {ch.solved ? (
                      <CheckCircle2 className="h-4 w-4 text-[var(--success)]" aria-label="Solved" />
                    ) : null}
                  </div>
                  <p className="text-xs text-[var(--muted-foreground)]">Topic: {ch.topicSlug}</p>
                </div>
                <Badge
                  variant={
                    ch.difficulty === 'EASY'
                      ? 'success'
                      : ch.difficulty === 'MEDIUM'
                        ? 'warning'
                        : 'destructive'
                  }
                >
                  {ch.difficulty}
                </Badge>
              </CardHeader>
              <CardContent className="flex justify-end">
                <Link to={`/challenges/${ch.slug}`}>
                  <Button size="sm">Solve Challenge</Button>
                </Link>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
