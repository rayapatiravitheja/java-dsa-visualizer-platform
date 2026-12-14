import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '@/features/auth/AuthContext';
import { AuthContext, type AuthContextValue } from '@/features/auth/authContextValue';
import { PublicNavbar } from '@/features/public/PublicNavbar';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

describe('PublicNavbar', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('renders unauthenticated controls, active route indicator, API health, and theme toggle', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(JSON.stringify({ status: 'UP', timestamp: '2026-12-14T00:00:00Z' }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );

    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/about']}>
            <PublicNavbar />
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(screen.getByText('AlgoViz Java')).toBeInTheDocument();
    expect(await screen.findByText('API: UP')).toBeInTheDocument();
    expect(fetchSpy).toHaveBeenCalledWith('/api/v1/health', expect.any(Object));

    const homeLink = screen.getByRole('link', { name: /Interactive Home/i });
    const aboutLink = screen.getByRole('link', { name: /Architecture/i });
    expect(aboutLink).toHaveAttribute('aria-current', 'page');
    expect(homeLink).not.toHaveAttribute('aria-current');

    expect(screen.getByRole('link', { name: /Sign In/i })).toHaveAttribute('href', '/login');
    const getStartedLink = screen.getByRole('link', { name: /Get Started/i });
    expect(getStartedLink).toHaveAttribute('href', '/register');
    expect(getStartedLink.querySelector('button')).toBeNull();

    const themeButton = screen.getByRole('button', { name: /Toggle color theme/i });
    expect(themeButton).toHaveTextContent(/Dark Theme/i);
    fireEvent.click(themeButton);
    expect(themeButton).toHaveTextContent(/Light Theme/i);
  });

  it('renders authenticated quick-launch controls and skips duplicate health fetch when healthStatus prop is provided', () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch');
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

    render(
      <ThemeProvider>
        <AuthContext.Provider value={authValue}>
          <MemoryRouter initialEntries={['/']}>
            <PublicNavbar healthStatus="UP" />
          </MemoryRouter>
        </AuthContext.Provider>
      </ThemeProvider>,
    );

    expect(fetchSpy).not.toHaveBeenCalled();
    expect(screen.getByText('API: UP')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Interactive Home/i })).toHaveAttribute(
      'aria-current',
      'page',
    );

    expect(screen.getByRole('link', { name: 'Dashboard' })).toHaveAttribute('href', '/dashboard');
    expect(screen.getByRole('link', { name: 'Visualizer' })).toHaveAttribute('href', '/visualizer');
    expect(screen.getByRole('link', { name: 'Sandbox' })).toHaveAttribute('href', '/sandbox');
    expect(screen.getByRole('link', { name: 'Courses' })).toHaveAttribute('href', '/courses');
    expect(screen.getByText('Ada Lovelace')).toBeInTheDocument();

    expect(screen.queryByRole('link', { name: /Sign In/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Get Started/i })).not.toBeInTheDocument();
  });

  it('renders API: DEGRADED when health fetch rejects and respects explicit healthStatus="CHECKING"', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockRejectedValueOnce(new Error('Network down'));

    const { unmount } = render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/']}>
            <PublicNavbar />
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(await screen.findByText('API: DEGRADED')).toBeInTheDocument();
    expect(fetchSpy).toHaveBeenCalledTimes(1);
    unmount();

    fetchSpy.mockClear();
    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/']}>
            <PublicNavbar healthStatus="CHECKING" />
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(screen.getByText('API: CHECKING')).toBeInTheDocument();
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  it('hides Sign In and Get Started while auth session is initializing', () => {
    const authValue: AuthContextValue = {
      user: null,
      accessToken: null,
      initializing: true,
      isAuthenticated: false,
      login: vi.fn(),
      register: vi.fn(),
      logout: vi.fn(),
      refreshProfile: vi.fn(),
      clearStoredRefreshToken: vi.fn(),
      setUser: vi.fn(),
    };

    render(
      <ThemeProvider>
        <AuthContext.Provider value={authValue}>
          <MemoryRouter initialEntries={['/']}>
            <PublicNavbar healthStatus="UP" />
          </MemoryRouter>
        </AuthContext.Provider>
      </ThemeProvider>,
    );

    expect(screen.getByText('AlgoViz Java')).toBeInTheDocument();
    expect(screen.getByText('API: UP')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Toggle color theme/i })).toBeInTheDocument();
    expect(screen.getByText('Checking session...')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Sign In/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Get Started/i })).not.toBeInTheDocument();
  });
});
