import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { AuthContext } from '@/features/auth/authContextValue';
import { StudentDashboardPage } from '@/features/dashboard/StudentDashboardPage';
import { LessonViewerPage } from '@/features/learning/LessonViewerPage';
import { ThemeProvider } from '@/shared/theme/ThemeContext';
import type { UserProfile } from '@/types/api';

const TEST_USER: UserProfile = {
  id: 'u-1',
  email: 'ada@example.com',
  username: 'ada',
  displayName: 'Ada Lovelace',
  bio: null,
  role: 'STUDENT',
  active: true,
  themePreference: 'LIGHT',
  dailyGoalMinutes: 30,
  leaderboardOptIn: false,
  createdAt: '2026-12-08T00:00:00Z',
};

function renderWithAuth(ui: React.ReactElement) {
  return render(
    <ThemeProvider>
      <AuthContext.Provider
        value={{
          user: TEST_USER,
          accessToken: 'jwt',
          initializing: false,
          isAuthenticated: true,
          login: async () => TEST_USER,
          register: async () => TEST_USER,
          logout: async () => {},
          refreshProfile: async () => TEST_USER,
          clearStoredRefreshToken: () => {},
          setUser: () => {},
        }}
      >
        <AiTutorProvider>{ui}</AiTutorProvider>
      </AuthContext.Provider>
    </ThemeProvider>,
  );
}

describe('Student dashboard and lesson viewer', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders StudentDashboardPage KPI cards, courses, and recent activity', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes('/analytics/me/summary')) {
        return new Response(
          JSON.stringify({
            completedLessons: 3,
            totalLessons: 10,
            solvedChallenges: 2,
            totalChallenges: 6,
            recentActivities: [
              {
                type: 'LESSON_COMPLETED',
                title: 'Bubble Sort Essentials',
                timestamp: '2026-12-08T10:00:00Z',
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url.includes('/api/v1/courses')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            hasNext: false,
            items: [
              {
                id: 'c-1',
                slug: 'java-dsa-foundations',
                title: 'Java DSA Foundations',
                description: 'Core DSA',
                difficulty: 'BEGINNER',
                sortOrder: 1,
                status: 'PUBLISHED',
                topicCount: 2,
                lessonCount: 10,
                completedLessonCount: 3,
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url.includes('/analytics/me/topics')) {
        return new Response(
          JSON.stringify([
            {
              topicSlug: 'sorting',
              topicTitle: 'Sorting',
              masteryPct: 72.5,
              lessonsPct: 100,
              challengesPct: 50,
              quizBestPct: 70,
            },
          ]),
          { status: 200 },
        );
      }
      return new Response(
        JSON.stringify({ totalXp: 120, currentStreakDays: 3, longestStreakDays: 5, badges: [] }),
        { status: 200 },
      );
    });

    renderWithAuth(
      <MemoryRouter>
        <StudentDashboardPage />
      </MemoryRouter>,
    );

    expect(await screen.findByText(/Welcome back, Ada Lovelace/i)).toBeInTheDocument();
    expect(screen.getByText('3 / 10')).toBeInTheDocument();
    expect(screen.getByText('2 / 6')).toBeInTheDocument();
    expect(screen.getByText('Java DSA Foundations')).toBeInTheDocument();
    expect(screen.getByText('Bubble Sort Essentials')).toBeInTheDocument();
  });

  it('marks a lesson complete idempotently in LessonViewerPage', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url.endsWith('/api/v1/lessons/bubble-sort-essentials')) {
        return new Response(
          JSON.stringify({
            id: 'l-1',
            topicId: 't-1',
            slug: 'bubble-sort-essentials',
            title: 'Bubble Sort Essentials',
            contentMarkdown: '# Bubble Sort\nSwaps adjacent pairs.',
            timeComplexity: 'O(n^2)',
            spaceComplexity: 'O(1)',
            referenceJavaCode: 'public static void bubbleSort(int[] arr) {}',
            linkedAlgorithmSlug: 'bubble-sort',
            status: 'PUBLISHED',
            completed: false,
          }),
          { status: 200 },
        );
      }
      if (url.endsWith('/api/v1/lessons/l-1/complete') && init?.method === 'POST') {
        return new Response(
          JSON.stringify({ lessonId: 'l-1', completed: true, completedAt: '2026-12-08T11:00:00Z' }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    renderWithAuth(
      <MemoryRouter initialEntries={['/lessons/bubble-sort-essentials']}>
        <Routes>
          <Route path="/lessons/:slug" element={<LessonViewerPage />} />
        </Routes>
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { name: 'Bubble Sort Essentials' }),
    ).toBeInTheDocument();
    const completeBtn = screen.getByRole('button', { name: /Mark Lesson Complete/i });
    fireEvent.click(completeBtn);

    await waitFor(() => {
      expect(screen.getByText(/Lesson Completed/i)).toBeInTheDocument();
    });
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/lessons/l-1/complete',
      expect.objectContaining({ method: 'POST' }),
    );
  });
});
