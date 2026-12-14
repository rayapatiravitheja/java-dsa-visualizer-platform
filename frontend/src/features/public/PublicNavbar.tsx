import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Code2, Moon, Sun } from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { apiRequest } from '@/lib/apiClient';
import { useTheme } from '@/shared/theme/themeContextValue';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import type { HealthStatusResponse } from '@/types/api';

export interface PublicNavbarProps {
  healthStatus?: 'UP' | 'DEGRADED' | 'CHECKING';
}

const PUBLIC_LINKS = [
  { to: '/', label: 'Interactive Home' },
  { to: '/about', label: 'Architecture' },
] as const;

const AUTH_QUICK_LINKS = [
  { to: '/dashboard', label: 'Dashboard' },
  { to: '/visualizer', label: 'Visualizer' },
  { to: '/sandbox', label: 'Sandbox' },
  { to: '/courses', label: 'Courses' },
] as const;

export function PublicNavbar({ healthStatus }: PublicNavbarProps) {
  const { pathname } = useLocation();
  const { isAuthenticated, initializing, user } = useAuth();
  const { resolvedTheme, toggleTheme } = useTheme();
  const [fetchedHealth, setFetchedHealth] = useState<'UP' | 'DEGRADED' | 'CHECKING'>('CHECKING');

  useEffect(() => {
    if (healthStatus !== undefined) {
      return;
    }
    let active = true;
    apiRequest<HealthStatusResponse>('/api/v1/health', { skipAuth: true, skipRefresh: true })
      .then((res) => {
        if (!active) {
          return;
        }
        if (res?.status === 'UP' || res?.status === 'DEGRADED') {
          setFetchedHealth(res.status);
        } else {
          setFetchedHealth('DEGRADED');
        }
      })
      .catch(() => {
        if (active) {
          setFetchedHealth('DEGRADED');
        }
      });
    return () => {
      active = false;
    };
  }, [healthStatus]);

  const effectiveHealth = healthStatus ?? fetchedHealth;
  const healthBadgeVariant =
    effectiveHealth === 'UP' ? 'success' : effectiveHealth === 'DEGRADED' ? 'warning' : 'outline';

  return (
    <header className="sticky top-0 z-30 border-b border-[var(--border)] bg-[var(--card)]/95 px-4 py-3 backdrop-blur sm:px-6">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-4">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <Code2 className="h-5 w-5 text-[var(--primary)]" aria-hidden="true" />
            <span>AlgoViz Java</span>
          </Link>

          <nav aria-label="Public navigation" className="flex flex-wrap items-center gap-1.5">
            {PUBLIC_LINKS.map((item) => {
              const isActive = pathname === item.to;
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  aria-current={isActive ? 'page' : undefined}
                  className={
                    isActive
                      ? 'rounded-md border border-[var(--primary)]/30 bg-[var(--primary)]/10 px-2.5 py-1 text-sm font-semibold text-[var(--primary)]'
                      : 'rounded-md px-2.5 py-1 text-sm text-[var(--muted-foreground)] transition-colors hover:bg-[var(--muted)] hover:text-[var(--foreground)]'
                  }
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Badge variant={healthBadgeVariant}>API: {effectiveHealth}</Badge>

          <Button variant="outline" size="sm" onClick={toggleTheme} aria-label="Toggle color theme">
            {resolvedTheme === 'DARK' ? (
              <>
                <Sun className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Light Theme</span>
              </>
            ) : (
              <>
                <Moon className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Dark Theme</span>
              </>
            )}
          </Button>

          {initializing ? (
            <span className="text-xs text-[var(--muted-foreground)]">Checking session...</span>
          ) : isAuthenticated && user ? (
            <div className="flex flex-wrap items-center gap-1.5">
              {AUTH_QUICK_LINKS.map((item) => (
                <Link
                  key={item.to}
                  to={item.to}
                  className="rounded-md border border-[var(--border)] bg-[var(--background)] px-2.5 py-1 text-xs font-medium text-[var(--foreground)] transition-colors hover:bg-[var(--muted)]"
                >
                  {item.label}
                </Link>
              ))}
              <span className="inline-flex items-center rounded-full border border-[var(--border)] bg-[var(--muted)] px-2.5 py-0.5 text-xs font-medium text-[var(--foreground)]">
                {user.displayName}
              </span>
            </div>
          ) : (
            <div className="flex flex-wrap items-center gap-2">
              <Link
                to="/login"
                className="px-2 py-1 text-sm font-medium hover:text-[var(--primary)]"
              >
                Sign In
              </Link>
              <Link
                to="/register"
                className="inline-flex h-8 items-center justify-center rounded-md bg-[var(--primary)] px-3 text-xs font-medium text-[var(--primary-foreground)] transition-colors hover:opacity-90"
              >
                Get Started
              </Link>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
