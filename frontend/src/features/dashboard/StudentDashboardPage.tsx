import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, CheckCircle2, Flame, Trophy } from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import type {
  CourseSummary,
  GamificationProfileResponse,
  PagedResponse,
  StudentProgressSummaryResponse,
  TopicMasteryItem,
} from '@/types/api';

export function StudentDashboardPage() {
  const { user } = useAuth();
  const [summary, setSummary] = useState<StudentProgressSummaryResponse | null>(null);
  const [courses, setCourses] = useState<CourseSummary[]>([]);
  const [topics, setTopics] = useState<TopicMasteryItem[]>([]);
  const [gamification, setGamification] = useState<GamificationProfileResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([
      apiRequest<StudentProgressSummaryResponse>('/api/v1/analytics/me/summary'),
      apiRequest<PagedResponse<CourseSummary>>('/api/v1/courses?page=0&size=6'),
      apiRequest<TopicMasteryItem[]>('/api/v1/analytics/me/topics'),
      apiRequest<GamificationProfileResponse>('/api/v1/gamification/me'),
    ])
      .then(([sum, coursePage, topicList, gam]) => {
        if (!active) {
          return;
        }
        setSummary(sum);
        setCourses(coursePage.items);
        setTopics(topicList);
        setGamification(gam);
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load dashboard data.');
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

  const avgMastery =
    topics.length > 0
      ? Math.round(topics.reduce((acc, item) => acc + item.masteryPct, 0) / topics.length)
      : 0;

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            Welcome back, {user?.displayName ?? 'Learner'}
          </h1>
          <p className="text-sm text-[var(--muted-foreground)]">
            Track your Java 21 DSA progress across lessons, interactive visualizations, and
            challenges.
          </p>
        </div>
        <div className="flex gap-2">
          <Link to="/visualizer/bubble-sort">
            <Button variant="outline" size="sm">
              Open Visualizer
            </Button>
          </Link>
          <Link to="/courses">
            <Button size="sm">Browse Courses</Button>
          </Link>
        </div>
      </div>

      {error ? <Alert variant="destructive">{error}</Alert> : null}

      {loading ? (
        <div className="grid gap-4 md:grid-cols-3">
          {[1, 2, 3].map((idx) => (
            <div
              key={idx}
              className="h-28 animate-pulse rounded-lg border border-[var(--border)] bg-[var(--muted)]"
            />
          ))}
        </div>
      ) : (
        <>
          <div className="grid gap-4 md:grid-cols-3">
            <Card>
              <CardHeader>
                <CardTitle>Lessons Completed</CardTitle>
                <BookOpen className="h-4 w-4 text-[var(--primary)]" aria-hidden="true" />
              </CardHeader>
              <CardContent>
                <p className="text-2xl font-bold tabular-nums">
                  {summary?.completedLessons ?? 0} / {summary?.totalLessons ?? 0}
                </p>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Challenges Solved</CardTitle>
                <Trophy className="h-4 w-4 text-[var(--success)]" aria-hidden="true" />
              </CardHeader>
              <CardContent>
                <p className="text-2xl font-bold tabular-nums">
                  {summary?.solvedChallenges ?? 0} / {summary?.totalChallenges ?? 0}
                </p>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Mastery &amp; Streak</CardTitle>
                <Flame className="h-4 w-4 text-[var(--warning)]" aria-hidden="true" />
              </CardHeader>
              <CardContent className="flex items-baseline justify-between">
                <span className="text-2xl font-bold tabular-nums">{avgMastery}%</span>
                <span className="text-xs text-[var(--muted-foreground)] tabular-nums">
                  {gamification?.currentStreakDays ?? 0} day streak · {gamification?.totalXp ?? 0}{' '}
                  XP
                </span>
              </CardContent>
            </Card>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle>Active Courses</CardTitle>
                <Link
                  to="/courses"
                  className="text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  View all
                </Link>
              </CardHeader>
              <CardContent className="space-y-4">
                {courses.length === 0 ? (
                  <p className="text-sm text-[var(--muted-foreground)]">
                    No published courses available yet.
                  </p>
                ) : (
                  courses.map((course) => {
                    const pct =
                      course.lessonCount > 0
                        ? (course.completedLessonCount / course.lessonCount) * 100
                        : 0;
                    return (
                      <div
                        key={course.id}
                        className="space-y-2 rounded-lg border border-[var(--border)] p-3.5"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <Link
                            to={`/courses/${course.slug}`}
                            className="font-medium hover:text-[var(--primary)] hover:underline"
                          >
                            {course.title}
                          </Link>
                          <Badge variant="outline">{course.difficulty}</Badge>
                        </div>
                        <ProgressBar
                          value={pct}
                          label={`${course.completedLessonCount}/${course.lessonCount} lessons`}
                        />
                      </div>
                    );
                  })
                )}
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Recent Activity</CardTitle>
                <Link
                  to="/analytics"
                  className="text-xs font-medium text-[var(--primary)] hover:underline"
                >
                  Topic Mastery
                </Link>
              </CardHeader>
              <CardContent>
                {!summary || summary.recentActivities.length === 0 ? (
                  <p className="text-sm text-[var(--muted-foreground)]">
                    Complete a lesson, assessment, or challenge to build your timeline.
                  </p>
                ) : (
                  <ul className="space-y-3">
                    {summary.recentActivities.map((item, idx) => (
                      <li
                        key={`${item.type}-${idx}`}
                        className="flex items-center justify-between gap-3 border-b border-[var(--border)] pb-2.5 last:border-0 last:pb-0"
                      >
                        <div className="flex items-center gap-2.5">
                          <CheckCircle2
                            className="h-4 w-4 text-[var(--success)]"
                            aria-hidden="true"
                          />
                          <div>
                            <p className="text-sm font-medium">{item.title}</p>
                            <p className="text-xs text-[var(--muted-foreground)]">{item.type}</p>
                          </div>
                        </div>
                        <span className="text-xs text-[var(--muted-foreground)] tabular-nums">
                          {new Date(item.timestamp).toLocaleDateString()}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </CardContent>
            </Card>
          </div>
        </>
      )}
    </div>
  );
}
