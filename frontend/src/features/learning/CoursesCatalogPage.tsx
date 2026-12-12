import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from '@/shared/ui/Card';
import { ProgressBar } from '@/shared/ui/ProgressBar';
import type { CourseDifficulty, CourseSummary, PagedResponse } from '@/types/api';

const DIFFICULTIES: Array<'ALL' | CourseDifficulty> = [
  'ALL',
  'BEGINNER',
  'INTERMEDIATE',
  'ADVANCED',
];

export function CoursesCatalogPage() {
  const [difficulty, setDifficulty] = useState<'ALL' | CourseDifficulty>('ALL');
  const [courses, setCourses] = useState<CourseSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const query = difficulty === 'ALL' ? '' : `&difficulty=${difficulty}`;
    apiRequest<PagedResponse<CourseSummary>>(`/api/v1/courses?page=0&size=24${query}`)
      .then((res) => {
        if (active) {
          setCourses(res.items);
          setError(null);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load courses.');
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
  }, [difficulty]);

  return (
    <div className="mx-auto max-w-6xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Java DSA Courses</h1>
          <p className="text-sm text-[var(--muted-foreground)]">
            Structured lessons paired with interactive visualizers and practice assessments.
          </p>
        </div>

        <div
          className="flex flex-wrap gap-2"
          role="group"
          aria-label="Filter courses by difficulty"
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
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-44 animate-pulse rounded-lg bg-[var(--muted)]" />
          ))}
        </div>
      ) : courses.length === 0 ? (
        <Card>
          <CardContent className="py-8 text-center text-sm text-[var(--muted-foreground)]">
            No published courses match the selected filter.
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {courses.map((course) => {
            const pct =
              course.lessonCount > 0 ? (course.completedLessonCount / course.lessonCount) * 100 : 0;
            return (
              <Card key={course.id} className="flex flex-col justify-between">
                <div>
                  <CardHeader>
                    <div>
                      <CardTitle>{course.title}</CardTitle>
                      <CardDescription className="mt-1">{course.description}</CardDescription>
                    </div>
                    <Badge variant="outline">{course.difficulty}</Badge>
                  </CardHeader>
                  <CardContent className="space-y-3">
                    <p className="text-xs text-[var(--muted-foreground)] tabular-nums">
                      {course.topicCount} topics · {course.lessonCount} lessons
                    </p>
                    <ProgressBar
                      value={pct}
                      label={`${course.completedLessonCount}/${course.lessonCount} completed`}
                    />
                  </CardContent>
                </div>
                <CardFooter>
                  <Link to={`/courses/${course.slug}`} className="w-full">
                    <Button className="w-full" size="sm">
                      Open Course
                    </Button>
                  </Link>
                </CardFooter>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
