import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { AuthContext } from '@/features/auth/authContextValue';
import { apiRequest, configureAuthTokenProvider } from '@/lib/apiClient';
import { useTheme } from '@/shared/theme/themeContextValue';
import type { AuthTokenResponse, LoginRequest, RegisterRequest, UserProfile } from '@/types/api';

const REFRESH_STORAGE_KEY = 'algoviz.refreshToken';

export function AuthProvider({ children }: { children: ReactNode }) {
  const { setPreference } = useTheme();
  const [user, setUser] = useState<UserProfile | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [initializing, setInitializing] = useState<boolean>(() => {
    return (
      typeof localStorage !== 'undefined' && Boolean(localStorage.getItem(REFRESH_STORAGE_KEY))
    );
  });

  const accessTokenRef = useRef<string | null>(accessToken);

  useEffect(() => {
    accessTokenRef.current = accessToken;
  }, [accessToken]);

  const clearStoredRefreshToken = useCallback(() => {
    localStorage.removeItem(REFRESH_STORAGE_KEY);
  }, []);

  const clearSession = useCallback(() => {
    accessTokenRef.current = null;
    setAccessToken(null);
    setUser(null);
    localStorage.removeItem(REFRESH_STORAGE_KEY);
  }, []);

  const applyTokenResponse = useCallback(
    (resp: AuthTokenResponse) => {
      accessTokenRef.current = resp.accessToken;
      setAccessToken(resp.accessToken);
      setUser(resp.user);
      localStorage.setItem(REFRESH_STORAGE_KEY, resp.refreshToken);
      setPreference(resp.user.themePreference);
      return resp.user;
    },
    [setPreference],
  );

  const refreshAccessToken = useCallback(async (): Promise<string | null> => {
    const refreshToken = localStorage.getItem(REFRESH_STORAGE_KEY);
    if (!refreshToken) {
      return null;
    }
    try {
      const resp = await apiRequest<AuthTokenResponse>('/api/v1/auth/refresh', {
        method: 'POST',
        body: JSON.stringify({ refreshToken }),
        skipAuth: true,
        skipRefresh: true,
      });
      applyTokenResponse(resp);
      return resp.accessToken;
    } catch {
      clearSession();
      return null;
    }
  }, [applyTokenResponse, clearSession]);

  useEffect(() => {
    configureAuthTokenProvider({
      getAccessToken: () => accessTokenRef.current,
      refreshAccessToken,
      onAuthFailure: clearSession,
    });
  }, [clearSession, refreshAccessToken]);

  useEffect(() => {
    if (!initializing) {
      return;
    }
    const refreshToken = localStorage.getItem(REFRESH_STORAGE_KEY);
    let active = true;
    if (!refreshToken) {
      Promise.resolve().then(() => {
        if (active) {
          setInitializing(false);
        }
      });
      return () => {
        active = false;
      };
    }
    apiRequest<AuthTokenResponse>('/api/v1/auth/refresh', {
      method: 'POST',
      body: JSON.stringify({ refreshToken }),
      skipAuth: true,
      skipRefresh: true,
    })
      .then((resp) => {
        if (active) {
          applyTokenResponse(resp);
        }
      })
      .catch(() => {
        if (active) {
          clearSession();
        }
      })
      .finally(() => {
        if (active) {
          setInitializing(false);
        }
      });
    return () => {
      active = false;
    };
  }, [initializing, applyTokenResponse, clearSession]);

  const login = useCallback(
    async (request: LoginRequest): Promise<UserProfile> => {
      const resp = await apiRequest<AuthTokenResponse>('/api/v1/auth/login', {
        method: 'POST',
        body: JSON.stringify(request),
        skipAuth: true,
        skipRefresh: true,
      });
      return applyTokenResponse(resp);
    },
    [applyTokenResponse],
  );

  const register = useCallback(async (request: RegisterRequest): Promise<UserProfile> => {
    return apiRequest<UserProfile>('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify(request),
      skipAuth: true,
      skipRefresh: true,
    });
  }, []);

  const logout = useCallback(async (): Promise<void> => {
    const refreshToken = localStorage.getItem(REFRESH_STORAGE_KEY);
    try {
      if (refreshToken && accessTokenRef.current) {
        await apiRequest<void>('/api/v1/auth/logout', {
          method: 'POST',
          body: JSON.stringify({ refreshToken }),
          skipRefresh: true,
        });
      }
    } catch {
      // Clear local session regardless of remote logout response
    } finally {
      clearSession();
    }
  }, [clearSession]);

  const refreshProfile = useCallback(async (): Promise<UserProfile | null> => {
    if (!accessTokenRef.current) {
      return null;
    }
    const profile = await apiRequest<UserProfile>('/api/v1/users/me');
    setUser(profile);
    setPreference(profile.themePreference);
    return profile;
  }, [setPreference]);

  return (
    <AuthContext.Provider
      value={{
        user,
        accessToken,
        initializing,
        isAuthenticated: Boolean(user && accessToken),
        login,
        register,
        logout,
        refreshProfile,
        clearStoredRefreshToken,
        setUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
