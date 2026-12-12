import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Circle, Cpu } from 'lucide-react';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import type { CourseDetailResponse } from '@/types/api';

export function CourseDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const [detail, setDetail] = useState<CourseDetailResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!slug) {
      return;
    }
    let active = true;
    apiRequest<CourseDetailResponse>(`/api/v1/courses/${slug}`)
      .then((res) => {
        if (active) {
          setDetail(res);
          setError(null);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load course.');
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
  }, [slug]);

  if (loading) {
    return <div className="h-48 animate-pulse rounded-lg bg-[var(--muted)]" />;
  }

  if (error || !detail) {
    return (
      <div className="mx-auto max-w-4xl space-y-4">
        <Link to="/courses">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" /> Back to Courses
          </Button>
        </Link>
        <Alert variant="destructive">{error ?? 'Course not found.'}</Alert>
      </div>
    );
  }

  const { course, topics } = detail;
  const pct = course.lessonCount > 0 ? (course.completedLessonCount / course.lessonCount) * 100 : 0;

  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div className="flex items-center justify-between gap-2">
        <Link to="/courses">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            <span>Back to Courses</span>
          </Button>
        </Link>
        <Badge variant="primary">{course.difficulty}</Badge>
      </div>

      <Card>
        <CardHeader>
          <div>
            <h1 className="text-2xl font-bold tracking-tight">{course.title}</h1>
            <CardDescription className="mt-1">{course.description}</CardDescription>
          </div>
        </CardHeader>
        <CardContent>
          <ProgressBar
            value={pct}
            label={`${course.completedLessonCount} of ${course.lessonCount} lessons completed`}
          />
        </CardContent>
      </Card>

      <div className="space-y-4">
        {topics.map((topic) => (
          <Card key={topic.id}>
            <CardHeader>
              <div>
                <CardTitle>{topic.title}</CardTitle>
                <CardDescription>{topic.description}</CardDescription>
              </div>
              <div className="flex flex-wrap gap-2">
                <Link to={`/challenges?topicSlug=${topic.slug}`}>
                  <Button variant="outline" size="sm">
                    Topic Challenges
                  </Button>
                </Link>
                <Link to={`/assessments/${topic.slug}`}>
                  <Button variant="secondary" size="sm">
                    Topic Quiz
                  </Button>
                </Link>
              </div>
            </CardHeader>
            <CardContent className="space-y-2">
              {topic.lessons.length === 0 ? (
                <p className="text-sm text-[var(--muted-foreground)]">No lessons published yet.</p>
              ) : (
                topic.lessons.map((lesson) => (
                  <div
                    key={lesson.id}
                    className="flex flex-wrap items-center justify-between gap-3 rounded-md border border-[var(--border)] px-3.5 py-2.5"
                  >
                    <Link
                      to={`/lessons/${lesson.slug}`}
                      className="flex items-center gap-2.5 text-sm font-medium hover:text-[var(--primary)] hover:underline"
                    >
                      {lesson.completed ? (
                        <CheckCircle2
                          className="h-4 w-4 text-[var(--success)]"
                          aria-label="Completed"
                        />
                      ) : (
                        <Circle
                          className="h-4 w-4 text-[var(--muted-foreground)]"
                          aria-label="Not completed"
                        />
                      )}
                      <span>{lesson.title}</span>
                    </Link>

                    <div className="flex items-center gap-2">
                      {lesson.linkedAlgorithmSlug ? (
                        <Link to={`/visualizer/${lesson.linkedAlgorithmSlug}`}>
                          <Button variant="ghost" size="sm">
                            <Cpu className="h-3.5 w-3.5" aria-hidden="true" />
                            <span>Visualize</span>
                          </Button>
                        </Link>
                      ) : null}
                      <Link to={`/lessons/${lesson.slug}`}>
                        <Button variant="outline" size="sm">
                          Read
                        </Button>
                      </Link>
                    </div>
                  </div>
                ))
              )}
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}
