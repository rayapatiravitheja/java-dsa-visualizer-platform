import { createContext, useContext } from 'react';
import type { LoginRequest, RegisterRequest, UserProfile } from '@/types/api';

export interface AuthContextValue {
  user: UserProfile | null;
  accessToken: string | null;
  initializing: boolean;
  isAuthenticated: boolean;
  login: (request: LoginRequest) => Promise<UserProfile>;
  register: (request: RegisterRequest) => Promise<UserProfile>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<UserProfile | null>;
  clearStoredRefreshToken: () => void;
  setUser: (user: UserProfile | null) => void;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}

export function resolveSafeRedirectPath(rawFrom: unknown): string {
  if (
    typeof rawFrom === 'string' &&
    rawFrom.startsWith('/') &&
    !rawFrom.startsWith('//') &&
    !rawFrom.startsWith('/\\') &&
    !/[\r\n]/.test(rawFrom)
  ) {
    return rawFrom;
  }
  return '/dashboard';
}
