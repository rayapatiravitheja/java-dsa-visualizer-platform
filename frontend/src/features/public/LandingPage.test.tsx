import { act, fireEvent, render, screen, within } from '@testing-library/react';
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

    // Verify 3-way segmented filter (All / Live Trace Only / Reference Only) + Space/Stable badges
    const allFilterBtn = within(directory).getByRole('button', { name: /^All$/i });
    const liveFilterBtn = within(directory).getByRole('button', { name: /^Live Trace Only$/i });
    const refFilterBtn = within(directory).getByRole('button', { name: /^Reference Only$/i });
    expect(allFilterBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(directory).getByText('Space: O(n + k)')).toBeInTheDocument();
    expect(within(directory).getByText('Unstable')).toBeInTheDocument();

    fireEvent.click(liveFilterBtn);
    expect(liveFilterBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(directory).getByText('Bubble Sort')).toBeInTheDocument();
    expect(within(directory).queryByText('Bucket Sort')).not.toBeInTheDocument();

    fireEvent.click(refFilterBtn);
    expect(refFilterBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(directory).getByText('Bucket Sort')).toBeInTheDocument();
    expect(within(directory).queryByText('Bubble Sort')).not.toBeInTheDocument();

    fireEvent.click(allFilterBtn);
    expect(within(directory).getByText('Bubble Sort')).toBeInTheDocument();

    // Verify Visualize deep-link href
    const visualizeLinks = within(directory).getAllByRole('link', { name: /^Visualize$/i });
    expect(visualizeLinks[0]).toHaveAttribute('href', '/visualizer/bubble-sort');

    // Switch back to All category, test Show all N matches toggle & Reset Filters
    fireEvent.click(within(tablist).getByRole('tab', { name: /^All \(/i }));
    const showAllBtn = within(directory).getByRole('button', { name: /Show all \d+ matches/i });
    fireEvent.click(showAllBtn);
    expect(
      within(directory).getByRole('button', { name: /Show fewer algorithms/i }),
    ).toBeInTheDocument();

    fireEvent.change(within(directory).getByLabelText('Search platform algorithms'), {
      target: { value: 'nonexistent-xyz-alg' },
    });
    expect(
      within(directory).getByText('No algorithms match your current filters.'),
    ).toBeInTheDocument();
    fireEvent.click(within(directory).getByRole('button', { name: /Reset Filters/i }));
    expect(within(directory).getByText('Linear Search')).toBeInTheDocument();

    // Search by keyword
    fireEvent.change(within(directory).getByLabelText('Search platform algorithms'), {
      target: { value: 'dijkstra' },
    });
    expect(within(directory).getByText("Dijkstra's Shortest Path")).toBeInTheDocument();
    expect(within(directory).queryByText('Bubble Sort')).not.toBeInTheDocument();
  });

  it('rejects blank Capacity W and Board Size without calling trace-preview', async () => {
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValue(new Response('{}', { status: 404 }));

    renderLanding();

    const playground = screen.getByTestId('public-trace-playground');

    fireEvent.click(within(playground).getByRole('tab', { name: /0\/1 Knapsack/i }));
    fireEvent.change(within(playground).getByLabelText(/Capacity W/i), { target: { value: '' } });
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));
    expect(
      await within(playground).findByText('Capacity W must be an integer between 0 and 15.'),
    ).toBeInTheDocument();

    fireEvent.click(within(playground).getByRole('tab', { name: /N-Queens/i }));
    fireEvent.change(within(playground).getByLabelText(/Board Size/i), {
      target: { value: '   ' },
    });
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));
    expect(
      await within(playground).findByText('Board Size must be an integer between 4 and 6.'),
    ).toBeInTheDocument();

    const previewCalls = fetchSpy.mock.calls.filter((call) =>
      String(call[0]).includes('/api/v1/public/trace-preview'),
    );
    expect(previewCalls).toHaveLength(0);
  });

  it('isolates per-tab async running state, step playback, and offline notices across tab switches', async () => {
    let resolvePendingPreview!: (value: Response) => void;
    const pendingPreviewPromise = new Promise<Response>((resolve) => {
      resolvePendingPreview = resolve;
    });

    vi.spyOn(globalThis, 'fetch').mockImplementation((input) => {
      const url = String(input);
      if (url.includes('/api/v1/public/trace-preview')) {
        return pendingPreviewPromise;
      }
      return Promise.resolve(new Response('{}', { status: 404 }));
    });

    renderLanding();

    const playground = screen.getByTestId('public-trace-playground');

    // Start live trace on Bubble Sort (leaves promise pending)
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));
    expect(within(playground).getByRole('button', { name: /Run Live Trace/i })).toBeDisabled();

    // Switch to KMP String while Bubble Sort request is still in-flight
    fireEvent.click(within(playground).getByRole('tab', { name: /KMP String/i }));
    expect(within(playground).getByRole('button', { name: /Run Live Trace/i })).not.toBeDisabled();

    // Advance KMP String to Step 2
    fireEvent.click(within(playground).getByRole('button', { name: 'Next step' }));
    expect(within(playground).getByText('Step 2 / 7')).toBeInTheDocument();

    // Resolve Bubble Sort request with 500 error (offline fallback) while user is on KMP tab
    await act(async () => {
      resolvePendingPreview(new Response('{}', { status: 500 }));
      await pendingPreviewPromise;
    });

    // KMP tab keeps Step 2 and does NOT show Bubble Sort's offline notice
    expect(within(playground).getByText('Step 2 / 7')).toBeInTheDocument();
    expect(
      within(playground).queryByText('Live trace preview offline — showing built-in trace.'),
    ).not.toBeInTheDocument();

    // Switch back to Bubble Sort tab and confirm its offline notice is preserved there
    fireEvent.click(within(playground).getByRole('tab', { name: /Bubble Sort/i }));
    expect(
      await within(playground).findByText('Live trace preview offline — showing built-in trace.'),
    ).toBeInTheDocument();
    expect(within(playground).getByText('Step 1 / 8')).toBeInTheDocument();
  });

  it('runs live trace previews for KMP, 0/1 Knapsack, and N-Queens and falls back on network failure', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url.includes('/api/v1/public/trace-preview')) {
        const body = JSON.parse(String(init?.body ?? '{}')) as { slug?: string };
        if (body.slug === 'kmp-pattern-matching') {
          const resp: TraceResponse = {
            algorithmSlug: 'kmp-pattern-matching',
            referenceJavaCode: '// kmp',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'FOUND',
                activeLine: 1,
                stateSnapshot: { text: 'abcde', pattern: 'cd', lps: [0, 0] },
                variables: { matchIndex: 2 },
                explanation: 'KMP live matched cd',
                metrics: { comparisons: 3, swaps: 0, steps: 1 },
              },
            ],
          };
          return new Response(JSON.stringify(resp), { status: 200 });
        }
        if (body.slug === 'zero-one-knapsack') {
          const resp: TraceResponse = {
            algorithmSlug: 'zero-one-knapsack',
            referenceJavaCode: '// knapsack',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: {
                  rows: ['0', 'I1'],
                  cols: ['0', '1', '2'],
                  cells: [
                    [0, 0, 0],
                    [0, 1, 1],
                  ],
                },
                variables: { maxValue: 1 },
                explanation: 'Knapsack live optimal 1',
                metrics: { comparisons: 2, swaps: 0, steps: 1 },
              },
            ],
          };
          return new Response(JSON.stringify(resp), { status: 200 });
        }
        if (body.slug === 'n-queens') {
          return Promise.reject(new Error('Network down'));
        }
      }
      return new Response('{}', { status: 404 });
    });

    renderLanding();
    const playground = screen.getByTestId('public-trace-playground');

    // KMP live trace
    fireEvent.click(within(playground).getByRole('tab', { name: /KMP String/i }));
    fireEvent.change(within(playground).getByLabelText(/^Text$/i), { target: { value: 'abcde' } });
    fireEvent.change(within(playground).getByLabelText(/^Pattern$/i), { target: { value: 'cd' } });
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));
    expect(await within(playground).findByText('KMP live matched cd')).toBeInTheDocument();

    // 0/1 Knapsack live trace
    fireEvent.click(within(playground).getByRole('tab', { name: /0\/1 Knapsack/i }));
    fireEvent.change(within(playground).getByLabelText(/Capacity W/i), { target: { value: '2' } });
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));
    expect(await within(playground).findByText('Knapsack live optimal 1')).toBeInTheDocument();

    // N-Queens offline fallback notice
    fireEvent.click(within(playground).getByRole('tab', { name: /N-Queens/i }));
    fireEvent.change(within(playground).getByLabelText(/Board Size/i), { target: { value: '5' } });
    fireEvent.click(within(playground).getByRole('button', { name: /Run Live Trace/i }));
    expect(
      await within(playground).findByText('Live trace preview offline — showing built-in trace.'),
    ).toBeInTheDocument();

    expect(
      fetchSpy.mock.calls.filter((c) => String(c[0]).includes('/api/v1/public/trace-preview')),
    ).toHaveLength(3);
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
