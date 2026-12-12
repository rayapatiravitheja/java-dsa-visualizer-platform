import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AdminConsolePage } from '@/features/admin/AdminConsolePage';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

describe('AdminConsolePage', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('manages users, confirms user suspension, updates AI quotas, and inspects audit logs', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url.startsWith('/api/v1/admin/users') && (!init?.method || init.method === 'GET')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            hasNext: false,
            items: [
              {
                id: 'u-2',
                email: 'bob@example.com',
                username: 'bob',
                displayName: 'Bob Learner',
                bio: null,
                role: 'STUDENT',
                active: true,
                themePreference: 'SYSTEM',
                dailyGoalMinutes: 30,
                leaderboardOptIn: false,
                createdAt: '2026-12-08T00:00:00Z',
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/admin/users/u-2/status' && init?.method === 'PATCH') {
        return new Response(
          JSON.stringify({
            id: 'u-2',
            email: 'bob@example.com',
            username: 'bob',
            displayName: 'Bob Learner',
            bio: null,
            role: 'STUDENT',
            active: false,
            themePreference: 'SYSTEM',
            dailyGoalMinutes: 30,
            leaderboardOptIn: false,
            createdAt: '2026-12-08T00:00:00Z',
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/admin/telemetry') {
        return new Response(
          JSON.stringify({
            apiStatus: 'UP',
            postgresStatus: 'UP',
            redisStatus: 'UP',
            sandboxQueueDepth: 2,
            aiCallsToday: 45,
            aiFallbackCountToday: 3,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/admin/quotas' && (!init?.method || init.method === 'GET')) {
        return new Response(
          JSON.stringify({
            dailyUserLimit: 25,
            dailyGlobalLimit: 500,
            maxPromptChars: 4000,
            cacheTtlSeconds: 86400,
            aiEnabled: true,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/admin/quotas' && init?.method === 'PUT') {
        return new Response(
          JSON.stringify({
            dailyUserLimit: 40,
            dailyGlobalLimit: 500,
            maxPromptChars: 4000,
            cacheTtlSeconds: 86400,
            aiEnabled: true,
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/admin/audit-logs')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            hasNext: false,
            items: [
              {
                id: 'log-1',
                actorUserId: 'admin-1',
                action: 'SUSPEND_USER',
                targetType: 'USER',
                targetId: 'u-2',
                detailsJson: { active: false },
                createdAt: '2026-12-08T12:00:00Z',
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
        <MemoryRouter>
          <AdminConsolePage />
        </MemoryRouter>
      </ThemeProvider>,
    );

    expect(await screen.findByText('Bob Learner')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Suspend/i }));
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Confirm Suspend/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/admin/users/u-2/status',
        expect.objectContaining({ method: 'PATCH' }),
      );
    });

    fireEvent.click(screen.getByRole('button', { name: /System & Quotas/i }));
    expect(await screen.findByText(/Postgres: UP/i)).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Daily User Limit/i), { target: { value: '40' } });
    fireEvent.click(screen.getByRole('button', { name: /Save Quota Configuration/i }));
    expect(await screen.findByText(/Quota settings saved/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Audit Logs/i }));
    await waitFor(() => {
      expect(screen.getAllByText('SUSPEND_USER').length).toBeGreaterThanOrEqual(2);
    });
    expect(screen.getByText(/USER:u-2/i)).toBeInTheDocument();
  });

  it('preserves unsaved quota edits and avoids refetching quotas when filtering audit logs or users', async () => {
    let quotaGets = 0;
    let filteredAuditFetched = false;
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url.startsWith('/api/v1/admin/users') && (!init?.method || init.method === 'GET')) {
        return new Response(
          JSON.stringify({
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            hasNext: false,
            items: [
              {
                id: 'u-2',
                email: 'bob@example.com',
                username: 'bob',
                displayName: 'Bob Learner',
                bio: null,
                role: 'STUDENT',
                active: true,
                themePreference: 'SYSTEM',
                dailyGoalMinutes: 30,
                leaderboardOptIn: false,
                createdAt: '2026-12-08T00:00:00Z',
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/admin/telemetry') {
        return new Response(
          JSON.stringify({
            apiStatus: 'UP',
            postgresStatus: 'UP',
            redisStatus: 'UP',
            sandboxQueueDepth: 0,
            aiCallsToday: 5,
            aiFallbackCountToday: 0,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/admin/quotas' && (!init?.method || init.method === 'GET')) {
        quotaGets++;
        return new Response(
          JSON.stringify({
            dailyUserLimit: 25,
            dailyGlobalLimit: 500,
            maxPromptChars: 4000,
            cacheTtlSeconds: 86400,
            aiEnabled: true,
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/admin/audit-logs')) {
        if (url.includes('action=SUSPEND_USER')) {
          filteredAuditFetched = true;
        }
        return new Response(
          JSON.stringify({
            page: 0,
            size: 20,
            totalElements: 0,
            totalPages: 0,
            hasNext: false,
            items: [],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <MemoryRouter>
          <AdminConsolePage />
        </MemoryRouter>
      </ThemeProvider>,
    );

    expect(await screen.findByText('Bob Learner')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /System & Quotas/i }));
    const limitInput = await screen.findByLabelText(/Daily User Limit/i);
    fireEvent.change(limitInput, { target: { value: '99' } });
    expect(limitInput).toHaveValue(99);

    fireEvent.click(screen.getByRole('button', { name: /Audit Logs/i }));
    fireEvent.change(screen.getByLabelText(/Filter by Action/i), {
      target: { value: 'SUSPEND_USER' },
    });
    await waitFor(() => expect(filteredAuditFetched).toBe(true));

    fireEvent.click(screen.getByRole('button', { name: /System & Quotas/i }));
    expect(await screen.findByLabelText(/Daily User Limit/i)).toHaveValue(99);
    expect(quotaGets).toBe(1);
  });
});
