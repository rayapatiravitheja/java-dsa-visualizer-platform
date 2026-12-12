import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Award, Flame, Lightbulb, Trophy } from 'lucide-react';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import type {
  GamificationProfileResponse,
  LeaderboardEntry,
  PagedResponse,
  TopicMasteryItem,
  TopicRecommendation,
} from '@/types/api';

export function AnalyticsPage() {
  const [topics, setTopics] = useState<TopicMasteryItem[]>([]);
  const [recommendations, setRecommendations] = useState<TopicRecommendation[]>([]);
  const [gamification, setGamification] = useState<GamificationProfileResponse | null>(null);
  const [leaderboard, setLeaderboard] = useState<LeaderboardEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([
      apiRequest<TopicMasteryItem[]>('/api/v1/analytics/me/topics'),
      apiRequest<TopicRecommendation[]>('/api/v1/analytics/me/recommendations'),
      apiRequest<GamificationProfileResponse>('/api/v1/gamification/me'),
      apiRequest<PagedResponse<LeaderboardEntry>>(
        '/api/v1/gamification/leaderboard?page=0&size=10',
      ),
    ])
      .then(([topicList, recs, gam, board]) => {
        if (!active) {
          return;
        }
        setTopics(topicList);
        setRecommendations(recs);
        setGamification(gam);
        setLeaderboard(board.items);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load analytics.');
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
  }, []);

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Learning Analytics &amp; Mastery</h1>
        <p className="text-sm text-[var(--muted-foreground)]">
          Weighted topic mastery combining lessons, solved coding challenges, and MCQ assessments.
        </p>
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}

      {loading ? (
        <div className="h-48 animate-pulse rounded-lg bg-[var(--muted)]" />
      ) : (
        <>
          <div className="grid gap-4 md:grid-cols-3">
            <Card>
              <CardHeader>
                <CardTitle>Total XP</CardTitle>
                <Trophy className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
              </CardHeader>
              <CardContent>
                <p className="text-2xl font-bold tabular-nums">{gamification?.totalXp ?? 0}</p>
              </CardContent>
            </Card>
            <Card>
              <CardHeader>
                <CardTitle>Study Streak</CardTitle>
                <Flame className="h-4 w-4 text-[var(--warning)]" aria-hidden="true" />
              </CardHeader>
              <CardContent>
                <p className="text-2xl font-bold tabular-nums">
                  {gamification?.currentStreakDays ?? 0} days
                </p>
                <p className="text-xs text-[var(--muted-foreground)] tabular-nums">
                  Longest: {gamification?.longestStreakDays ?? 0} days
                </p>
              </CardContent>
            </Card>
            <Card>
              <CardHeader>
                <CardTitle>Earned Badges</CardTitle>
                <Award className="h-4 w-4 text-[var(--success)]" aria-hidden="true" />
              </CardHeader>
              <CardContent>
                <p className="text-2xl font-bold tabular-nums">
                  {gamification?.badges.length ?? 0}
                </p>
              </CardContent>
            </Card>
          </div>

          <Card>
            <CardHeader>
              <CardTitle>Topic Mastery Breakdown</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              {topics.length === 0 ? (
                <p className="text-sm text-[var(--muted-foreground)]">
                  No topic mastery recorded yet.
                </p>
              ) : (
                topics.map((t) => (
                  <div
                    key={t.topicSlug}
                    className="space-y-2 rounded-lg border border-[var(--border)] p-3.5"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-medium">{t.topicTitle}</span>
                      <div className="flex flex-wrap gap-2 text-xs text-[var(--muted-foreground)] tabular-nums">
                        <span>Lessons: {t.lessonsPct}%</span>
                        <span>Challenges: {t.challengesPct}%</span>
                        <span>Quiz Best: {t.quizBestPct ?? '—'}%</span>
                      </div>
                    </div>
                    <ProgressBar value={t.masteryPct} label="Overall topic mastery" />
                  </div>
                ))
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div className="flex items-center gap-2">
                <Award className="h-4 w-4 text-[var(--success)]" aria-hidden="true" />
                <CardTitle>Achievement Badges</CardTitle>
              </div>
            </CardHeader>
            <CardContent>
              {!gamification || gamification.badges.length === 0 ? (
                <p className="text-sm text-[var(--muted-foreground)]">
                  Complete lessons, pass MCQ assessments, or solve Java challenges to unlock your
                  first achievement badge.
                </p>
              ) : (
                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                  {gamification.badges.map((badge) => (
                    <div
                      key={badge.code}
                      className="space-y-1.5 rounded-lg border border-[var(--border)] bg-[var(--muted)]/20 p-3"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-medium">{badge.name}</span>
                        <Badge variant="success">Unlocked</Badge>
                      </div>
                      <p className="text-xs text-[var(--muted-foreground)]">{badge.description}</p>
                      <p className="text-[11px] text-[var(--muted-foreground)] tabular-nums">
                        Earned {new Date(badge.awardedAt).toLocaleDateString()}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>

          <div className="grid gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <div className="flex items-center gap-2">
                  <Lightbulb className="h-4 w-4 text-[var(--warning)]" aria-hidden="true" />
                  <CardTitle>Recommended Next Focus</CardTitle>
                </div>
              </CardHeader>
              <CardContent className="space-y-3">
                {recommendations.length === 0 ? (
                  <p className="text-sm text-[var(--muted-foreground)]">
                    All published topics mastered!
                  </p>
                ) : (
                  recommendations.map((rec) => (
                    <div
                      key={rec.topicSlug}
                      className="flex flex-wrap items-center justify-between gap-3 rounded border border-[var(--border)] p-3 text-sm"
                    >
                      <div className="space-y-0.5">
                        <p className="font-medium">{rec.topicTitle}</p>
                        <p className="text-xs text-[var(--muted-foreground)]">{rec.reason}</p>
                      </div>
                      <div className="flex items-center gap-2">
                        <Badge variant="outline">{rec.currentMasteryPct}%</Badge>
                        <Link to={`/challenges?topicSlug=${rec.topicSlug}`}>
                          <Button variant="outline" size="sm">
                            Practice
                          </Button>
                        </Link>
                        <Link to={`/assessments/${rec.topicSlug}`}>
                          <Button variant="secondary" size="sm">
                            Quiz
                          </Button>
                        </Link>
                      </div>
                    </div>
                  ))
                )}
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Opt-In Leaderboard</CardTitle>
                <Link
                  to="/settings/profile"
                  className="text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  Privacy Settings
                </Link>
              </CardHeader>
              <CardContent>
                {leaderboard.length === 0 ? (
                  <p className="text-sm text-[var(--muted-foreground)]">
                    No leaderboard activity yet.
                  </p>
                ) : (
                  <div className="space-y-2 text-sm">
                    {leaderboard.map((entry) => (
                      <div
                        key={entry.rank}
                        className="flex items-center justify-between rounded border border-[var(--border)] px-3 py-2"
                      >
                        <div className="flex items-center gap-2.5">
                          <Badge variant="outline">#{entry.rank}</Badge>
                          <span className="font-medium">{entry.displayName}</span>
                        </div>
                        <span className="text-xs text-[var(--muted-foreground)] tabular-nums">
                          {entry.totalXp} XP · {entry.currentStreakDays}d streak
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </CardContent>
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
