import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { App, AppRoutes } from '@/App';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { AuthProvider } from '@/features/auth/AuthContext';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

describe('App routing and landing shell', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ status: 'UP', timestamp: '2026-12-08T00:00:00Z' }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );
  });

  it('renders AlgoViz Java landing page with live health status and theme toggle', async () => {
    render(<App />);
    expect(screen.getByText('AlgoViz Java')).toBeInTheDocument();
    expect(
      screen.getByRole('heading', {
        name: /Interactive Java Data Structures & Algorithms Platform/i,
      }),
    ).toBeInTheDocument();
    expect(await screen.findByText(/API: UP/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Toggle color theme/i })).toBeInTheDocument();
  });

  it('resolves lazy-loaded protected routes cleanly inside Suspense when authenticated', async () => {
    localStorage.setItem('algoviz.refreshToken', 'test-refresh');

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes('/api/v1/auth/refresh')) {
        return new Response(
          JSON.stringify({
            accessToken: 'test-access',
            refreshToken: 'test-refresh',
            tokenType: 'Bearer',
            expiresInSeconds: 900,
            user: {
              id: 'u-1',
              email: 'ada@algoviz.dev',
              username: 'ada',
              displayName: 'Ada Lovelace',
              bio: null,
              role: 'STUDENT',
              active: true,
              themePreference: 'SYSTEM',
              dailyGoalMinutes: 30,
              leaderboardOptIn: true,
              createdAt: '2026-12-08T00:00:00Z',
            },
          }),
          { status: 200 },
        );
      }
      if (url.includes('/api/v1/analytics/me/summary')) {
        return new Response(
          JSON.stringify({
            completedLessons: 1,
            totalLessons: 3,
            solvedChallenges: 1,
            totalChallenges: 2,
            recentActivities: [],
          }),
          { status: 200 },
        );
      }
      if (url.includes('/api/v1/gamification/me')) {
        return new Response(
          JSON.stringify({
            totalXp: 100,
            currentStreakDays: 2,
            longestStreakDays: 2,
            badges: [],
          }),
          { status: 200 },
        );
      }
      if (url.includes('/api/v1/analytics/me/recommendations')) {
        return new Response(JSON.stringify([]), { status: 200 });
      }
      if (url.includes('/api/v1/courses')) {
        return new Response(
          JSON.stringify({ items: [], page: 0, size: 24, totalItems: 0, totalPages: 0 }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 200 });
    });

    render(
      <ThemeProvider>
        <AuthProvider>
          <AiTutorProvider>
            <MemoryRouter initialEntries={['/dashboard']}>
              <AppRoutes />
            </MemoryRouter>
          </AiTutorProvider>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(await screen.findByText(/Welcome back, Ada Lovelace/i)).toBeInTheDocument();

    const navChrome = screen.getByLabelText(/Workspace navigation/i);
    const tutorButton = screen.getByRole('button', { name: /AI Tutor/i });
    expect(navChrome).toBeInTheDocument();
    expect(tutorButton).toBeInTheDocument();

    fireEvent.click(screen.getByRole('link', { name: /Courses & Lessons/i }));

    expect(screen.getByLabelText(/Workspace navigation/i)).toBe(navChrome);
    expect(screen.getByRole('button', { name: /AI Tutor/i })).toBe(tutorButton);
    expect(await screen.findByRole('heading', { name: /Java DSA Courses/i })).toBeInTheDocument();
    expect(screen.getByLabelText(/Workspace navigation/i)).toBe(navChrome);
  });
});
