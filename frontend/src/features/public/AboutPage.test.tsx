import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '@/features/auth/AuthContext';
import { AuthContext, type AuthContextValue } from '@/features/auth/authContextValue';
import { AboutPage } from '@/features/public/AboutPage';
import { FALLBACK_SHOWCASE } from '@/features/public/publicShowcaseData';
import { ThemeProvider } from '@/shared/theme/ThemeContext';
import type { PublicShowcaseResponse } from '@/types/api';

function renderAbout(authOverride?: AuthContextValue) {
  return render(
    <ThemeProvider>
      {authOverride ? (
        <AuthContext.Provider value={authOverride}>
          <MemoryRouter initialEntries={['/about']}>
            <AboutPage />
          </MemoryRouter>
        </AuthContext.Provider>
      ) : (
        <AuthProvider>
          <MemoryRouter initialEntries={['/about']}>
            <AboutPage />
          </MemoryRouter>
        </AuthProvider>
      )}
    </ThemeProvider>,
  );
}

describe('AboutPage interactive architecture & sandbox defense explorer', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('hydrates /api/v1/public/showcase, renders all 3 courses, and displays unauthenticated CTAs', async () => {
    const customShowcase: PublicShowcaseResponse = {
      ...FALLBACK_SHOWCASE,
      totalAlgorithms: 215,
      liveTraceCount: 41,
      ragDocumentCount: 224,
      challengeCount: 14,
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

    renderAbout();

    expect(screen.getByRole('heading', { name: /AlgoViz Java Architecture/i })).toBeInTheDocument();
    expect(await screen.findByText('API: UP')).toBeInTheDocument();

    const metrics = screen.getByLabelText('Architecture showcase metrics');
    expect(await within(metrics).findByText('215')).toBeInTheDocument();
    expect(within(metrics).getByText('41')).toBeInTheDocument();
    expect(within(metrics).getByText('224')).toBeInTheDocument();

    const header = screen.getByLabelText('Architecture blueprint header');
    expect(within(header).getByRole('link', { name: /Get Started Free/i })).toHaveAttribute(
      'href',
      '/register',
    );
    expect(within(header).getByRole('link', { name: /Back to Interactive Home/i })).toHaveAttribute(
      'href',
      '/',
    );

    const curriculum = screen.getByLabelText('Curriculum progression explorer');
    expect(
      within(curriculum).getByText('Java Data Structures & Algorithms Foundations'),
    ).toBeInTheDocument();
    expect(
      within(curriculum).getByText('Java Core Structures & Graph Algorithms'),
    ).toBeInTheDocument();
    expect(
      within(curriculum).getByText('Java Algorithmic Paradigms & Advanced Topics'),
    ).toBeInTheDocument();
    expect(within(curriculum).getByRole('link', { name: /Browse Courses/i })).toHaveAttribute(
      'href',
      '/courses',
    );
    expect(within(curriculum).getByRole('link', { name: /Coding Challenges/i })).toHaveAttribute(
      'href',
      '/challenges',
    );
    expect(within(curriculum).getByRole('link', { name: /^Visualizer$/i })).toHaveAttribute(
      'href',
      '/visualizer',
    );
  });

  it('switches across all 4 architecture pipeline stages with aria-pressed and updates inspector details', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('{}', { status: 404 }));

    renderAbout();

    const pipeline = screen.getByLabelText('Interactive architecture pipeline explorer');
    const inspector = within(pipeline).getByTestId('architecture-stage-inspector');

    const stage1Btn = within(pipeline).getByRole('button', { name: /React 19 Route-Split SPA/i });
    const stage2Btn = within(pipeline).getByRole('button', {
      name: /Spring Boot 3 Modular API/i,
    });
    const stage3Btn = within(pipeline).getByRole('button', {
      name: /Hardened Docker Java 21 Sandbox/i,
    });
    const stage4Btn = within(pipeline).getByRole('button', {
      name: /Gemini \+ 212-Doc RAG & Redis Cache/i,
    });

    // Stage 1 active initially
    expect(stage1Btn).toHaveAttribute('aria-pressed', 'true');
    expect(stage2Btn).toHaveAttribute('aria-pressed', 'false');
    expect(within(inspector).getByText('React.lazy')).toBeInTheDocument();

    // Switch to Stage 2
    fireEvent.click(stage2Btn);
    expect(stage1Btn).toHaveAttribute('aria-pressed', 'false');
    expect(stage2Btn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText('Spring Boot 3 Modular API')).toBeInTheDocument();
    expect(within(inspector).getAllByText(/CurriculumSeedRunner/i).length).toBeGreaterThanOrEqual(
      1,
    );
    expect(within(inspector).getByText(/V1__init_schema\.sql/i)).toBeInTheDocument();
    expect(within(inspector).getByText(/OpenApiContractParityTest/i)).toBeInTheDocument();

    // Switch to Stage 3
    fireEvent.click(stage3Btn);
    expect(stage2Btn).toHaveAttribute('aria-pressed', 'false');
    expect(stage3Btn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText('Hardened Docker Java 21 Sandbox')).toBeInTheDocument();
    expect(within(inspector).getByText(/SANDBOX_RUN_TIMEOUT_MS=3000/)).toBeInTheDocument();
    expect(within(inspector).getByText('3000 ms / 256 MB')).toBeInTheDocument();

    // Switch to Stage 4
    fireEvent.click(stage4Btn);
    expect(stage3Btn).toHaveAttribute('aria-pressed', 'false');
    expect(stage4Btn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText(/Gemini \+ 212-Doc RAG & Redis Cache/i)).toBeInTheDocument();
    expect(within(inspector).getByText('FallbackAiTutorProvider')).toBeInTheDocument();
  });

  it('updates Stage 2 and Stage 4 inspector panels dynamically when hydrated showcase metrics arrive', async () => {
    const customShowcase: PublicShowcaseResponse = {
      ...FALLBACK_SHOWCASE,
      totalAlgorithms: 240,
      liveTraceCount: 48,
      categoryCount: 15,
      courseCount: 4,
      lessonCount: 30,
      challengeCount: 18,
      ragDocumentCount: 256,
    };

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes('/api/v1/public/showcase')) {
        return new Response(JSON.stringify(customShowcase), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderAbout();

    const metrics = screen.getByLabelText('Architecture showcase metrics');
    expect(await within(metrics).findByText('240')).toBeInTheDocument();

    const pipeline = screen.getByLabelText('Interactive architecture pipeline explorer');
    const inspector = within(pipeline).getByTestId('architecture-stage-inspector');

    fireEvent.click(within(pipeline).getByRole('button', { name: /Spring Boot 3 Modular API/i }));
    expect(within(inspector).getByText('240')).toBeInTheDocument();
    expect(within(inspector).getByText('48')).toBeInTheDocument();
    expect(within(inspector).getByText('15')).toBeInTheDocument();
    expect(
      within(inspector).getByText(
        /CurriculumSeedRunner seeds 240 algorithms across 15 categories, 4 courses, 30 lessons, and 18 challenges/i,
      ),
    ).toBeInTheDocument();

    fireEvent.click(
      within(pipeline).getByRole('button', { name: /Gemini \+ 256-Doc RAG & Redis Cache/i }),
    );
    expect(within(inspector).getByText('256')).toBeInTheDocument();
    expect(
      within(inspector).getByText(/grounds context across 256 DSA documents/i),
    ).toBeInTheDocument();
  });

  it('falls back cleanly to FALLBACK_SHOWCASE when /api/v1/public/showcase payload is missing required fields', async () => {
    const malformedShowcase = {
      totalAlgorithms: 999,
      liveTraceCount: 99,
      categoryCount: 99,
      // Missing courseCount, lessonCount, challengeCount, ragDocumentCount
      algorithms: FALLBACK_SHOWCASE.algorithms,
      courses: FALLBACK_SHOWCASE.courses,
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
        return new Response(JSON.stringify(malformedShowcase), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderAbout();

    expect(await screen.findByText('API: UP')).toBeInTheDocument();
    const metrics = screen.getByLabelText('Architecture showcase metrics');
    expect(within(metrics).queryByText('999')).not.toBeInTheDocument();
    expect(
      within(metrics).getByText(String(FALLBACK_SHOWCASE.totalAlgorithms)),
    ).toBeInTheDocument();
    expect(
      within(metrics).getByText(String(FALLBACK_SHOWCASE.ragDocumentCount)),
    ).toBeInTheDocument();
  });

  it('switches across all 5 sandbox threat scenarios and updates code, Docker flags, and verdict badge', () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('{}', { status: 404 }));

    renderAbout();

    const simulator = screen.getByLabelText('Sandbox threat defense simulator');
    const inspector = within(simulator).getByTestId('sandbox-threat-inspector');

    const exitBtn = within(simulator).getByRole('button', {
      name: /System\.exit\(0\) Termination/i,
    });
    const networkBtn = within(simulator).getByRole('button', {
      name: /Outbound Socket Exfiltration/i,
    });
    const forgeBtn = within(simulator).getByRole('button', {
      name: /Stdout Verdict Forge \/ Nonce Spoof/i,
    });
    const loopBtn = within(simulator).getByRole('button', { name: /Infinite Loop O\(∞\)/i });
    const forkBtn = within(simulator).getByRole('button', {
      name: /Fork Bomb \/ Memory Exhaustion/i,
    });

    // Scenario 1 initially active
    expect(exitBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText(/System\.exit\(0\);/)).toBeInTheDocument();
    expect(within(inspector).getByText('_AlgoVizRunner nonce')).toBeInTheDocument();
    expect(within(inspector).getByText('SECURITY_VIOLATION')).toBeInTheDocument();

    // Scenario 2: Outbound Socket Exfiltration
    fireEvent.click(networkBtn);
    expect(exitBtn).toHaveAttribute('aria-pressed', 'false');
    expect(networkBtn).toHaveAttribute('aria-pressed', 'true');
    expect(
      within(inspector).getByText(/new Socket\("collect\.example\.invalid", 443\)/),
    ).toBeInTheDocument();
    expect(within(inspector).getByText('--network=none')).toBeInTheDocument();
    expect(within(inspector).getByText('--cap-drop=ALL')).toBeInTheDocument();
    expect(within(inspector).getByText('seccomp-jvm21.json (EPERM)')).toBeInTheDocument();
    expect(within(inspector).getByText('RUNTIME_ERROR')).toBeInTheDocument();

    // Scenario 3: Stdout Verdict Forge / Nonce Spoof
    fireEvent.click(forgeBtn);
    expect(forgeBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText(/__AV_END__:fake-nonce/)).toBeInTheDocument();
    expect(within(inspector).getByText('OutputStream.nullOutputStream()')).toBeInTheDocument();
    expect(within(inspector).getByText('MessageDigest.isEqual()')).toBeInTheDocument();
    expect(within(inspector).getByText('SECURITY_VIOLATION')).toBeInTheDocument();

    // Scenario 4: Infinite Loop
    fireEvent.click(loopBtn);
    expect(loopBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText(/while \(true\)/)).toBeInTheDocument();
    expect(within(inspector).getByText('SANDBOX_RUN_TIMEOUT_MS=3000')).toBeInTheDocument();
    expect(within(inspector).getByText('TIMEOUT')).toBeInTheDocument();

    // Scenario 5: Fork Bomb / Memory Exhaustion
    fireEvent.click(forkBtn);
    expect(forkBtn).toHaveAttribute('aria-pressed', 'true');
    expect(within(inspector).getByText('--pids-limit=64')).toBeInTheDocument();
    expect(within(inspector).getByText('--memory=256m')).toBeInTheDocument();
    expect(within(inspector).getByText('RUNTIME_ERROR')).toBeInTheDocument();
  });

  it('renders authenticated workspace CTAs when user is signed in', () => {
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

    renderAbout(authValue);

    const header = screen.getByLabelText('Architecture blueprint header');
    expect(within(header).getByRole('link', { name: /Open Dashboard/i })).toHaveAttribute(
      'href',
      '/dashboard',
    );
    expect(within(header).getByRole('link', { name: /Explore Courses/i })).toHaveAttribute(
      'href',
      '/courses',
    );
    expect(
      within(header).queryByRole('link', { name: /Get Started Free/i }),
    ).not.toBeInTheDocument();
  });
});
