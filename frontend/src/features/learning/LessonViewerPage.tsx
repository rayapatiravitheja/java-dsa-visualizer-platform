import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Bot, CheckCircle2, Cpu } from 'lucide-react';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { ApiClientError, apiRequest } from '@/lib/apiClient';
import { Alert } from '@/shared/ui/Alert';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Card, CardContent, CardHeader } from '@/shared/ui/Card';
import { CodeBlock } from '@/shared/ui/CodeBlock';
import { MarkdownView } from '@/shared/ui/MarkdownView';
import type { LessonCompletionResponse, LessonDetailResponse } from '@/types/api';

export function LessonViewerPage() {
  const { slug } = useParams<{ slug: string }>();
  const { openTutor } = useAiTutor();
  const [lesson, setLesson] = useState<LessonDetailResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [marking, setMarking] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!slug) {
      return;
    }
    let active = true;
    apiRequest<LessonDetailResponse>(`/api/v1/lessons/${slug}`)
      .then((res) => {
        if (active) {
          setLesson(res);
          setError(null);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof ApiClientError ? err.message : 'Unable to load lesson.');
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

  const handleComplete = async () => {
    if (!lesson) {
      return;
    }
    setMarking(true);
    try {
      const res = await apiRequest<LessonCompletionResponse>(
        `/api/v1/lessons/${lesson.id}/complete`,
        {
          method: 'POST',
        },
      );
      setLesson((prev) => (prev ? { ...prev, completed: res.completed } : prev));
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Could not mark lesson complete.');
    } finally {
      setMarking(false);
    }
  };

  if (loading) {
    return <div className="h-64 animate-pulse rounded-lg bg-[var(--muted)]" />;
  }

  if (error || !lesson) {
    return (
      <div className="mx-auto max-w-4xl space-y-4">
        <Link to="/courses">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" /> Back to Courses
          </Button>
        </Link>
        <Alert variant="destructive">{error ?? 'Lesson not found.'}</Alert>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link to="/courses">
          <Button variant="ghost" size="sm">
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            <span>Back to Courses</span>
          </Button>
        </Link>

        <div className="flex flex-wrap items-center gap-2">
          {lesson.linkedAlgorithmSlug ? (
            <Link to={`/visualizer/${lesson.linkedAlgorithmSlug}`}>
              <Button variant="outline" size="sm">
                <Cpu className="h-4 w-4" aria-hidden="true" />
                <span>Open in Visualizer</span>
              </Button>
            </Link>
          ) : null}

          <Button
            variant="outline"
            size="sm"
            onClick={() =>
              openTutor({
                mode: 'EXPLAIN_ALGORITHM',
                lessonId: lesson.id,
                algorithmSlug: lesson.linkedAlgorithmSlug,
                codeSnippet: lesson.referenceJavaCode,
                contextLabel: `Lesson: ${lesson.title}`,
              })
            }
          >
            <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
            <span>Ask AI Tutor</span>
          </Button>

          {lesson.completed ? (
            <Badge variant="success">
              <CheckCircle2 className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Lesson Completed</span>
            </Badge>
          ) : (
            <Button size="sm" loading={marking} onClick={handleComplete}>
              Mark Lesson Complete
            </Button>
          )}
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-7">
          <CardHeader>
            <div className="space-y-2">
              <h1 className="text-2xl font-bold tracking-tight">{lesson.title}</h1>
              <div className="flex flex-wrap gap-2">
                {lesson.timeComplexity ? (
                  <Badge variant="primary">Time: {lesson.timeComplexity}</Badge>
                ) : null}
                {lesson.spaceComplexity ? (
                  <Badge variant="outline">Space: {lesson.spaceComplexity}</Badge>
                ) : null}
              </div>
            </div>
          </CardHeader>
          <CardContent>
            <MarkdownView content={lesson.contentMarkdown} />
          </CardContent>
        </Card>

        <div className="lg:col-span-5">
          <CodeBlock code={lesson.referenceJavaCode} title="Reference Java 21 Implementation" />
        </div>
      </div>
    </div>
  );
}
