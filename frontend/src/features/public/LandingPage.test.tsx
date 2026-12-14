import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '@/features/auth/AuthContext';
import { AuthContext, type AuthContextValue } from '@/features/auth/authContextValue';
import { LandingPage } from '@/features/public/LandingPage';
import { FALLBACK_SHOWCASE } from '@/features/public/publicShowcaseData';
import { ThemeProvider } from '@/shared/theme/ThemeContext';
import type { PublicShowcaseResponse, TraceResponse } from '@/types/api';

function renderLanding(authOverride?: AuthContextValue) {
  return render(
    <ThemeProvider>
      {authOverride ? (
        <AuthContext.Provider value={authOverride}>
          <MemoryRouter initialEntries={['/']}>
            <LandingPage />
          </MemoryRouter>
        </AuthContext.Provider>
      ) : (
        <AuthProvider>
          <MemoryRouter initialEntries={['/']}>
            <LandingPage />
          </MemoryRouter>
        </AuthProvider>
      )}
    </ThemeProvider>,
  );
}

describe('LandingPage and PublicTracePlayground', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('hydrates live showcase telemetry from /api/v1/public/showcase and renders logged-out CTAs', async () => {
    const customShowcase: PublicShowcaseResponse = {
      ...FALLBACK_SHOWCASE,
      totalAlgorithms: 225,
      liveTraceCount: 42,
      categoryCount: 14,
      courseCount: 4,
      lessonCount: 28,
      challengeCount: 15,
      ragDocumentCount: 240,
    };

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes('/api/v1/health')) {
        return new Response(JSON.stringify({ status: 'UP', timestamp: '2026-12-14T00:00:00Z' }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url.includes('/api/v1/public/showcase')) {
        return new Response(JSON.stringify(customShowcase), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderLanding();

    expect(
      screen.getByRole('heading', {
        name: /Interactive Java Data Structures & Algorithms Platform/i,
      }),
    ).toBeInTheDocument();
    expect(await screen.findByText('API: UP')).toBeInTheDocument();

    const telemetry = screen.getByLabelText('Live platform telemetry');
    expect(await within(telemetry).findByText('225')).toBeInTheDocument();
    expect(within(telemetry).getByText('42')).toBeInTheDocument();
    expect(within(telemetry).getByText('240')).toBeInTheDocument();
    expect(within(telemetry).getByText('15')).toBeInTheDocument();

    const hero = screen.getByLabelText('Platform hero and live trace playground');
    expect(within(hero).getByRole('link', { name: /Get Started Free/i })).toHaveAttribute(
      'href',
      '/register',
    );
    expect(within(hero).getByRole('link', { name: /^Sign In$/i })).toHaveAttribute(
      'href',
      '/login',
    );
    expect(within(hero).getByRole('link', { name: /Platform Architecture/i })).toHaveAttribute(
      'href',
      '/about',
    );
  });

  it('switches across all 4 playground paradigms, executes POST /api/v1/public/trace-preview, and navigates steps', async () => {
    const customTrace: TraceResponse = {
      algorithmSlug: 'bubble-sort',
      referenceJavaCode: 'public static void bubbleSort(int[] arr) {\n  // live trace\n}',
      totalSteps: 2,
      steps: [
        {
          stepIndex: 0,
          operationType: 'COMPARE',
          activeLine: 1,
          stateSnapshot: {
            array: [9, 2, 7],
            activeIndices: [0, 1],
            sortedIndices: [],
            pivotIndex: null,
          },
          variables: { i: 0, j: 0 },
          explanation: 'Live API: Compare 9 and 2',
          metrics: { comparisons: 1, swaps: 0, steps: 1 },
        },
        {
          stepIndex: 1,
          operationType: 'DONE',
          activeLine: 2,
          stateSnapshot: {
            array: [2, 7, 9],
            activeIndices: [],
            sortedIndices: [0, 1, 2],
            pivotIndex: null,
          },
          variables: { n: 3 },
          explanation: 'Live API: Sorted [2, 7, 9]',
          metrics: { comparisons: 3, swaps: 2, steps: 2 },
        },
      ],
    };

    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes('/api/v1/health')) {
        return new Response(JSON.stringify({ status: 'UP', timestamp: '2026-12-14T00:00:00Z' }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url.includes('/api/v1/public/showcase')) {
        return new Response(JSON.stringify(FALLBACK_SHOWCASE), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url.includes('/api/v1/public/trace-preview')) {
        return new Response(JSON.stringify(customTrace), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderLanding();

    const playground = screen.getByTestId('public-trace-playground');
    expect(within(playground).getByTestId('array-bar-renderer')).toBeInTheDocument();
    expect(within(playground).getByText('Step 1 / 8')).toBeInTheDocument();
    expect(within(playground).getByRole('link', { name: /Open Full Visualizer/i })).toHaveAttribute(
      'href',
      '/visualizer/bubble-sort',
    );

    // Step navigation on built-in Bubble Sort trace
    fireEvent.click(within(playground).getByRole('button', { name: 'Next step' }));
    expect(within(playground).getByText('Step 2 / 8')).toBeInTheDocument();
    expect(within(playground).getByText('Compare arr[0]=5 and arr[1]=1')).toBeInTheDocument();

    // Run live trace with custom Bubble Sort input
    fireEvent.change(within(playground).getByLabelText(/^Array$/i), {
      target: { value: '9, 2, 7' },
    });
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));

    expect(await within(playground).findByText('Live API: Compare 9 and 2')).toBeInTheDocument();
    expect(within(playground).getByText('Step 1 / 2')).toBeInTheDocument();
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/public/trace-preview',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ slug: 'bubble-sort', arrayInput: [9, 2, 7] }),
      }),
    );

    fireEvent.click(within(playground).getByRole('button', { name: 'Next step' }));
    expect(within(playground).getByText('Live API: Sorted [2, 7, 9]')).toBeInTheDocument();
    fireEvent.click(within(playground).getByRole('button', { name: 'Reset playback' }));
    expect(within(playground).getByText('Step 1 / 2')).toBeInTheDocument();

    // Switch to KMP String
    fireEvent.click(within(playground).getByRole('tab', { name: /KMP String/i }));
    expect(within(playground).getByTestId('string-pattern-renderer')).toBeInTheDocument();
    expect(within(playground).getByLabelText(/^Text$/i)).toBeInTheDocument();
    expect(within(playground).getByLabelText(/^Pattern$/i)).toBeInTheDocument();
    expect(within(playground).getByRole('link', { name: /Open Full Visualizer/i })).toHaveAttribute(
      'href',
      '/visualizer/kmp-pattern-matching',
    );

    // Switch to 0/1 Knapsack
    fireEvent.click(within(playground).getByRole('tab', { name: /0\/1 Knapsack/i }));
    expect(within(playground).getByTestId('dp-grid-renderer')).toBeInTheDocument();
    expect(within(playground).getByLabelText(/Capacity W/i)).toBeInTheDocument();
    expect(within(playground).getByRole('link', { name: /Open Full Visualizer/i })).toHaveAttribute(
      'href',
      '/visualizer/zero-one-knapsack',
    );

    // Switch to N-Queens
    fireEvent.click(within(playground).getByRole('tab', { name: /N-Queens/i }));
    expect(within(playground).getByTestId('backtracking-renderer')).toBeInTheDocument();
    expect(within(playground).getByLabelText(/Board Size/i)).toBeInTheDocument();
    expect(within(playground).getByRole('link', { name: /Open Full Visualizer/i })).toHaveAttribute(
      'href',
      '/visualizer/n-queens',
    );
  });

  it('filters the 14-category directory by category pill, Live Trace Only toggle, and search keyword', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('{}', { status: 404 }));

    renderLanding();

    const directory = screen.getByLabelText('Interactive algorithm directory explorer');
    const tablist = within(directory).getByRole('tablist', { name: 'Algorithm categories' });
    const tabs = within(tablist).getAllByRole('tab');
    // 1 "All" tab + 14 category tabs = 15
    expect(tabs).toHaveLength(15);

    // Click Sorting category pill
    fireEvent.click(within(tablist).getByRole('tab', { name: /Sorting \(/i }));
    expect(within(directory).getByText('Bubble Sort')).toBeInTheDocument();
    expect(within(directory).getByText('Bucket Sort')).toBeInTheDocument();
    expect(within(directory).queryByText('N-Queens')).not.toBeInTheDocument();

    // Toggle Live Trace Only hides Bucket Sort (traceSupported: false)
    fireEvent.click(within(directory).getByLabelText(/Live Trace Only/i));
    expect(within(directory).getByText('Bubble Sort')).toBeInTheDocument();
    expect(within(directory).queryByText('Bucket Sort')).not.toBeInTheDocument();

    // Verify Visualize deep-link href
    const visualizeLinks = within(directory).getAllByRole('link', { name: /^Visualize$/i });
    expect(visualizeLinks[0]).toHaveAttribute('href', '/visualizer/bubble-sort');

    // Switch back to All and search by keyword
    fireEvent.click(within(tablist).getByRole('tab', { name: /^All \(/i }));
    fireEvent.change(within(directory).getByLabelText('Search platform algorithms'), {
      target: { value: 'dijkstra' },
    });
    expect(within(directory).getByText("Dijkstra's Shortest Path")).toBeInTheDocument();
    expect(within(directory).queryByText('Bubble Sort')).not.toBeInTheDocument();
  });

  it('renders auth-aware workspace CTAs when user is authenticated', () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ status: 'UP', timestamp: '2026-12-14T00:00:00Z' }), {
        status: 200,
      }),
    );

    const authValue: AuthContextValue = {
      user: {
        id: 'u-1',
        email: 'ada@algoviz.dev',
        username: 'ada',
        displayName: 'Ada Lovelace',
        bio: null,
        role: 'STUDENT',
        active: true,
        themePreference: 'LIGHT',
        dailyGoalMinutes: 30,
        leaderboardOptIn: true,
        createdAt: '2026-12-14T00:00:00Z',
      },
      accessToken: 'jwt-token',
      initializing: false,
      isAuthenticated: true,
      login: vi.fn(),
      register: vi.fn(),
      logout: vi.fn(),
      refreshProfile: vi.fn(),
      clearStoredRefreshToken: vi.fn(),
      setUser: vi.fn(),
    };

    renderLanding(authValue);

    const hero = screen.getByLabelText('Platform hero and live trace playground');
    expect(within(hero).getByRole('link', { name: /Open Dashboard/i })).toHaveAttribute(
      'href',
      '/dashboard',
    );
    expect(within(hero).getByRole('link', { name: /Launch Visualizer/i })).toHaveAttribute(
      'href',
      '/visualizer',
    );
    expect(within(hero).getByRole('link', { name: /Java Sandbox/i })).toHaveAttribute(
      'href',
      '/sandbox',
    );
    expect(within(hero).queryByRole('link', { name: /Get Started Free/i })).not.toBeInTheDocument();
  });
});
