import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiClientError, apiRequest, configureAuthTokenProvider } from '@/lib/apiClient';

describe('apiClient', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    configureAuthTokenProvider({
      getAccessToken: () => 'initial-token',
      refreshAccessToken: async () => null,
      onAuthFailure: () => {},
    });
  });

  it('attaches Bearer token and parses structured ErrorResponse cleanly', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          code: 'VALIDATION_ERROR',
          message: 'Request validation failed',
          timestamp: '2026-12-08T00:00:00Z',
          correlationId: 'cid-1',
          path: '/api/v1/users/me',
          fieldErrors: [{ field: 'dailyGoalMinutes', reason: 'must be >= 5' }],
        }),
        { status: 400, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    await expect(
      apiRequest('/api/v1/users/me', {
        method: 'PATCH',
        body: JSON.stringify({ dailyGoalMinutes: 1 }),
      }),
    ).rejects.toMatchObject({
      name: 'ApiClientError',
      status: 400,
      code: 'VALIDATION_ERROR',
      fieldErrors: [{ field: 'dailyGoalMinutes', reason: 'must be >= 5' }],
    });

    const callHeaders = new Headers(fetchMock.mock.calls[0]?.[1]?.headers);
    expect(callHeaders.get('Authorization')).toBe('Bearer initial-token');
  });

  it('rotates expired access token on 401 and retries original request once', async () => {
    const onAuthFailure = vi.fn();
    configureAuthTokenProvider({
      getAccessToken: () => 'expired-token',
      refreshAccessToken: async () => 'fresh-token',
      onAuthFailure,
    });

    const fetchMock = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            code: 'UNAUTHORIZED',
            message: 'Expired token',
            timestamp: '2026-12-08T00:00:00Z',
            correlationId: 'cid-1',
            path: '/api/v1/courses',
          }),
          { status: 401, headers: { 'Content-Type': 'application/json' } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ items: [] }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

    const result = await apiRequest<{ items: unknown[] }>('/api/v1/courses');
    expect(result.items).toEqual([]);
    expect(fetchMock).toHaveBeenCalledTimes(2);
    const retryHeaders = new Headers(fetchMock.mock.calls[1]?.[1]?.headers);
    expect(retryHeaders.get('Authorization')).toBe('Bearer fresh-token');
    expect(onAuthFailure).not.toHaveBeenCalled();
  });

  it('invokes onAuthFailure when 401 refresh rotation returns null', async () => {
    const onAuthFailure = vi.fn();
    configureAuthTokenProvider({
      getAccessToken: () => 'expired-token',
      refreshAccessToken: async () => null,
      onAuthFailure,
    });

    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          code: 'UNAUTHORIZED',
          message: 'Expired',
          timestamp: '2026-12-08T00:00:00Z',
          correlationId: 'cid-2',
          path: '/api/v1/courses',
        }),
        { status: 401, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    await expect(apiRequest('/api/v1/courses')).rejects.toBeInstanceOf(ApiClientError);
    expect(onAuthFailure).toHaveBeenCalledTimes(1);
  });
});
