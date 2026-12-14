import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation, useParams } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '@/features/auth/AuthContext';
import { resolveSafeRedirectPath } from '@/features/auth/authContextValue';
import { LoginPage } from '@/features/auth/LoginPage';
import { ProfileSettingsPage } from '@/features/auth/ProfileSettingsPage';
import { RegisterPage } from '@/features/auth/RegisterPage';
import { ProtectedRoute, RoleGuard } from '@/features/auth/RouteGuards';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

describe('Authentication and RBAC guards', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('redirects unauthenticated visitors from protected routes to login', async () => {
    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/dashboard']}>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route
                path="/dashboard"
                element={
                  <ProtectedRoute>
                    <div>Secret Dashboard</div>
                  </ProtectedRoute>
                }
              />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(
      await screen.findByRole('heading', { name: /Sign In to AlgoViz Java/i }),
    ).toBeInTheDocument();
    expect(screen.queryByText('Secret Dashboard')).not.toBeInTheDocument();
  });

  it('logs in a student and blocks STUDENT role from ADMIN RoleGuard', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          accessToken: 'jwt-123',
          refreshToken: 'ref-456',
          tokenType: 'Bearer',
          expiresInSeconds: 900,
          user: {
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
          },
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/login']}>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route
                path="/dashboard"
                element={
                  <ProtectedRoute>
                    <RoleGuard allowedRoles={['ADMIN']}>
                      <div>Admin Secrets</div>
                    </RoleGuard>
                  </ProtectedRoute>
                }
              />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    fireEvent.change(screen.getByLabelText(/Email or Username/i), { target: { value: 'ada' } });
    fireEvent.change(screen.getByLabelText(/Password/i), { target: { value: 'StrongPass123!' } });
    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));

    await waitFor(() => {
      expect(screen.getByText(/Insufficient Permissions/i)).toBeInTheDocument();
    });
    expect(screen.queryByText('Admin Secrets')).not.toBeInTheDocument();
  });

  it('surfaces duplicate conflict error on registration', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          code: 'EMAIL_EXISTS',
          message: 'Email is already registered',
          timestamp: '2026-12-08T00:00:00Z',
          correlationId: 'c1',
          path: '/api/v1/auth/register',
        }),
        { status: 409, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/register']}>
            <Routes>
              <Route path="/register" element={<RegisterPage />} />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    fireEvent.change(screen.getByLabelText(/Display Name/i), { target: { value: 'Ada' } });
    fireEvent.change(screen.getByLabelText(/^Username$/i), { target: { value: 'ada_l' } });
    fireEvent.change(screen.getByLabelText(/^Email$/i), { target: { value: 'ada@example.com' } });
    fireEvent.change(screen.getByLabelText(/^Password$/i), { target: { value: 'StrongPass123!' } });
    fireEvent.click(screen.getByRole('button', { name: /Create Student Account/i }));

    expect(await screen.findByText(/Email is already registered/i)).toBeInTheDocument();
  });

  it('clears stored refresh token from localStorage after password change', async () => {
    localStorage.setItem('algoviz.refreshToken', 'stale-refresh-token');
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === '/api/v1/auth/refresh' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({
            accessToken: 'jwt-123',
            refreshToken: 'active-refresh-token',
            tokenType: 'Bearer',
            expiresInSeconds: 900,
            user: {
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
            },
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        );
      }
      if (url === '/api/v1/auth/change-password' && init?.method === 'POST') {
        return new Response(null, { status: 204 });
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/settings/profile']}>
            <Routes>
              <Route path="/settings/profile" element={<ProfileSettingsPage />} />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(
      await screen.findByRole('heading', { name: /Profile & Security Settings/i }),
    ).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Current Password/i), {
      target: { value: 'OldPass123!' },
    });
    fireEvent.change(screen.getByLabelText(/New Password/i), {
      target: { value: 'NewStrongPass123!' },
    });
    fireEvent.click(screen.getByRole('button', { name: /Update Password/i }));

    expect(await screen.findByText(/Password updated successfully/i)).toBeInTheDocument();
    expect(localStorage.getItem('algoviz.refreshToken')).toBeNull();
  });

  it('preserves deep-link route and state across login and register redirects', async () => {
    function DeepLinkVisualizerStub() {
      const { slug } = useParams();
      return <div>Visualizer Target: {slug}</div>;
    }

    function SandboxStateStub() {
      const location = useLocation();
      const state = location.state as { sourceCode?: string } | null;
      return <div>Sandbox Code: {state?.sourceCode ?? 'none'}</div>;
    }

    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          accessToken: 'jwt-123',
          refreshToken: 'ref-456',
          tokenType: 'Bearer',
          expiresInSeconds: 900,
          user: {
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
          },
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    const { unmount } = render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/visualizer/kmp-pattern-matching']}>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route
                path="/visualizer/:slug"
                element={
                  <ProtectedRoute>
                    <DeepLinkVisualizerStub />
                  </ProtectedRoute>
                }
              />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(
      await screen.findByRole('heading', { name: /Sign In to AlgoViz Java/i }),
    ).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Email or Username/i), { target: { value: 'ada' } });
    fireEvent.change(screen.getByLabelText(/Password/i), { target: { value: 'StrongPass123!' } });
    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));

    expect(await screen.findByText('Visualizer Target: kmp-pattern-matching')).toBeInTheDocument();
    unmount();

    localStorage.clear();
    vi.restoreAllMocks();
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/auth/register') {
        return new Response(
          JSON.stringify({
            id: 'u-2',
            email: 'grace@example.com',
            username: 'grace',
            displayName: 'Grace Hopper',
            bio: null,
            role: 'STUDENT',
            active: true,
            themePreference: 'LIGHT',
            dailyGoalMinutes: 30,
            leaderboardOptIn: false,
            createdAt: '2026-12-08T00:00:00Z',
          }),
          { status: 201, headers: { 'Content-Type': 'application/json' } },
        );
      }
      if (url === '/api/v1/auth/login') {
        return new Response(
          JSON.stringify({
            accessToken: 'jwt-999',
            refreshToken: 'ref-999',
            tokenType: 'Bearer',
            expiresInSeconds: 900,
            user: {
              id: 'u-2',
              email: 'grace@example.com',
              username: 'grace',
              displayName: 'Grace Hopper',
              bio: null,
              role: 'STUDENT',
              active: true,
              themePreference: 'LIGHT',
              dailyGoalMinutes: 30,
              leaderboardOptIn: false,
              createdAt: '2026-12-08T00:00:00Z',
            },
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter
            initialEntries={[
              { pathname: '/sandbox', state: { sourceCode: 'public class Main {}' } },
            ]}
          >
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route
                path="/sandbox"
                element={
                  <ProtectedRoute>
                    <SandboxStateStub />
                  </ProtectedRoute>
                }
              />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(
      await screen.findByRole('heading', { name: /Sign In to AlgoViz Java/i }),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('link', { name: /Create a student account/i }));
    expect(
      await screen.findByRole('heading', { name: /Create Student Account/i }),
    ).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Display Name/i), { target: { value: 'Grace Hopper' } });
    fireEvent.change(screen.getByLabelText(/^Username$/i), { target: { value: 'grace' } });
    fireEvent.change(screen.getByLabelText(/^Email$/i), { target: { value: 'grace@example.com' } });
    fireEvent.change(screen.getByLabelText(/^Password$/i), { target: { value: 'StrongPass123!' } });
    fireEvent.click(screen.getByRole('button', { name: /Create Student Account/i }));

    expect(await screen.findByText('Sandbox Code: public class Main {}')).toBeInTheDocument();
  });

  it('preserves query string and hash across ProtectedRoute redirect and login', async () => {
    function QueryHashVisualizerStub() {
      const location = useLocation();
      return (
        <div>
          Full Path: {location.pathname}
          {location.search}
          {location.hash}
        </div>
      );
    }

    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          accessToken: 'jwt-123',
          refreshToken: 'ref-456',
          tokenType: 'Bearer',
          expiresInSeconds: 900,
          user: {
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
          },
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    render(
      <ThemeProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={['/visualizer/bubble-sort?tab=trace#step-2']}>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route
                path="/visualizer/:slug"
                element={
                  <ProtectedRoute>
                    <QueryHashVisualizerStub />
                  </ProtectedRoute>
                }
              />
            </Routes>
          </MemoryRouter>
        </AuthProvider>
      </ThemeProvider>,
    );

    expect(
      await screen.findByRole('heading', { name: /Sign In to AlgoViz Java/i }),
    ).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Email or Username/i), { target: { value: 'ada' } });
    fireEvent.change(screen.getByLabelText(/Password/i), { target: { value: 'StrongPass123!' } });
    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));

    expect(
      await screen.findByText('Full Path: /visualizer/bubble-sort?tab=trace#step-2'),
    ).toBeInTheDocument();
  });

  it('rejects open-redirect targets and falls back to /dashboard', async () => {
    const unsafeTargets = ['//evil.com', '/\\evil.com', 'https://evil.com'];

    for (const unsafeTarget of unsafeTargets) {
      expect(resolveSafeRedirectPath(unsafeTarget)).toBe('/dashboard');
      localStorage.clear();
      vi.restoreAllMocks();

      vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            accessToken: 'jwt-123',
            refreshToken: 'ref-456',
            tokenType: 'Bearer',
            expiresInSeconds: 900,
            user: {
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
            },
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        ),
      );

      const { unmount } = render(
        <ThemeProvider>
          <AuthProvider>
            <MemoryRouter initialEntries={[{ pathname: '/login', state: { from: unsafeTarget } }]}>
              <Routes>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/dashboard" element={<div>Safe Dashboard Fallback</div>} />
              </Routes>
            </MemoryRouter>
          </AuthProvider>
        </ThemeProvider>,
      );

      fireEvent.change(screen.getByLabelText(/Email or Username/i), { target: { value: 'ada' } });
      fireEvent.change(screen.getByLabelText(/Password/i), {
        target: { value: 'StrongPass123!' },
      });
      fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));

      expect(await screen.findByText('Safe Dashboard Fallback')).toBeInTheDocument();
      unmount();
    }
  });
});
