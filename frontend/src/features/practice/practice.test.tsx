import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { AnalyticsPage } from '@/features/analytics/AnalyticsPage';
import { AssessmentPage } from '@/features/practice/AssessmentPage';
import { ChallengeWorkspacePage } from '@/features/practice/ChallengeWorkspacePage';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

describe('Challenges, Assessments, and Analytics pages', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('submits coding challenge solution and renders public tests without hidden tests', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === '/api/v1/challenges/two-sum') {
        return new Response(
          JSON.stringify({
            id: 'ch-1',
            slug: 'two-sum',
            title: 'Two Sum',
            descriptionMarkdown: 'Return indices adding up to target.',
            difficulty: 'EASY',
            starterCode: 'public class Solution { }',
            methodSignature: 'int[] twoSum(int[] nums, int target)',
            timeLimitMs: 3000,
            memoryLimitMb: 256,
            publicTestCases: [
              {
                ordinal: 1,
                inputPayload: '2,7,11,15|9',
                expectedOutput: '[0,1]',
                explanation: '2+7=9',
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/challenges/two-sum/submissions')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 10,
            totalElements: 0,
            totalPages: 0,
            hasNext: false,
            items: [],
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/drafts')) {
        return new Response(
          JSON.stringify({
            contextType: 'CHALLENGE',
            challengeId: 'ch-1',
            sourceCode: '',
            stdinPayload: null,
            updatedAt: null,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/challenges/two-sum/submit' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({ submissionId: 'sub-1', jobId: 'job-2', verdict: 'PENDING' }),
          { status: 202 },
        );
      }
      if (url === '/api/v1/executions/job-2/events') {
        return new Response('unavailable', { status: 503 });
      }
      if (url === '/api/v1/executions/job-2') {
        return new Response(
          JSON.stringify({
            jobId: 'job-2',
            jobType: 'CHALLENGE',
            status: 'COMPLETED',
            stdout: null,
            stderr: null,
            compileError: null,
            exitCode: 0,
            executionTimeMs: 45,
            verdictSummary: { verdict: 'ACCEPTED', passedTests: 3, totalTests: 3 },
            createdAt: '2026-12-08T00:00:00Z',
            completedAt: '2026-12-08T00:00:01Z',
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <MemoryRouter initialEntries={['/challenges/two-sum']}>
            <Routes>
              <Route path="/challenges/:slug" element={<ChallengeWorkspacePage />} />
            </Routes>
          </MemoryRouter>
        </AiTutorProvider>
      </ThemeProvider>,
    );

    expect(await screen.findByRole('heading', { name: 'Two Sum' })).toBeInTheDocument();
    expect(screen.getByText('2,7,11,15|9')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Submit Solution/i }));
    await waitFor(() => {
      expect(screen.getByText(/3 \/ 3 tests passed/i)).toBeInTheDocument();
    });
  });

  it('grades MCQ assessment and displays per-question feedback', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === '/api/v1/assessments/sorting-quiz') {
        return new Response(
          JSON.stringify({
            id: 'q-1',
            slug: 'sorting-quiz',
            title: 'Sorting Fundamentals',
            description: 'Big-O quiz',
            passingScorePct: 70,
            questions: [
              {
                id: 'qq-1',
                ordinal: 1,
                questionMarkdown: 'Best-case Bubble Sort complexity?',
                options: [
                  { id: 'a', text: 'O(n)' },
                  { id: 'b', text: 'O(n^2)' },
                ],
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/assessments/sorting-quiz/attempts')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 10,
            totalElements: 0,
            totalPages: 0,
            hasNext: false,
            items: [],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/assessments/sorting-quiz/submit' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({
            attemptId: 'att-1',
            scorePct: 100,
            correctCount: 1,
            totalQuestions: 1,
            passed: true,
            submittedAt: '2026-12-08T00:00:00Z',
            feedback: [
              {
                questionId: 'qq-1',
                selectedOptionId: 'a',
                correctOptionId: 'a',
                isCorrect: true,
                explanationMarkdown: 'Early exit flag breaks in linear time.',
              },
            ],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <MemoryRouter initialEntries={['/assessments/sorting-quiz']}>
          <Routes>
            <Route path="/assessments/:slug" element={<AssessmentPage />} />
          </Routes>
        </MemoryRouter>
      </ThemeProvider>,
    );

    expect(await screen.findByText(/Best-case Bubble Sort complexity/i)).toBeInTheDocument();
    fireEvent.click(screen.getByLabelText('O(n)'));
    fireEvent.click(screen.getByRole('button', { name: /Submit Assessment/i }));

    expect(await screen.findByText(/Score: 100%/i)).toBeInTheDocument();
    expect(screen.getByText(/Early exit flag breaks in linear time/i)).toBeInTheDocument();
  });

  it('renders AnalyticsPage mastery, recommendations, and leaderboard', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/analytics/me/topics') {
        return new Response(
          JSON.stringify([
            {
              topicSlug: 'sorting',
              topicTitle: 'Sorting & Searching',
              masteryPct: 80,
              lessonsPct: 100,
              challengesPct: 50,
              quizBestPct: 100,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/analytics/me/recommendations') {
        return new Response(
          JSON.stringify([
            {
              topicSlug: 'trees',
              topicTitle: 'Trees',
              reason: 'Complete remaining lessons in Trees',
              currentMasteryPct: 20,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/gamification/me') {
        return new Response(
          JSON.stringify({
            totalXp: 240,
            currentStreakDays: 4,
            longestStreakDays: 6,
            badges: [
              {
                code: 'FIRST_LESSON',
                name: 'First Byte Mastered',
                description: 'Complete your first published Java DSA lesson.',
                awardedAt: '2026-12-09T00:00:00Z',
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/gamification/leaderboard')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 10,
            totalElements: 1,
            totalPages: 1,
            hasNext: false,
            items: [{ rank: 1, displayName: 'Ada Lovelace', totalXp: 240, currentStreakDays: 4 }],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <AnalyticsPage />
        </MemoryRouter>
      </ThemeProvider>,
    );

    expect(await screen.findByText('Sorting & Searching')).toBeInTheDocument();
    expect(screen.getByText(/Complete remaining lessons in Trees/i)).toBeInTheDocument();
    expect(screen.getByText('First Byte Mastered')).toBeInTheDocument();
    expect(screen.getByText('Ada Lovelace')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Quiz' })).toHaveAttribute(
      'href',
      '/assessments/trees',
    );
  });
});
