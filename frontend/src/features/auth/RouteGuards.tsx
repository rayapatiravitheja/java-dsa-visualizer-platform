import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from '@/features/auth/authContextValue';
import { Card, CardContent, CardHeader, CardTitle } from '@/shared/ui/Card';
import type { UserRole } from '@/types/api';

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated, initializing } = useAuth();
  const location = useLocation();

  if (initializing) {
    return (
      <div className="flex min-h-screen items-center justify-center text-sm text-[var(--muted-foreground)]">
        Restoring session...
      </div>
    );
  }

  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        replace
        state={{
          from: `${location.pathname}${location.search}${location.hash}`,
          fromState: location.state,
        }}
      />
    );
  }

  return <>{children}</>;
}

export function RoleGuard({
  allowedRoles,
  children,
}: {
  allowedRoles: UserRole[];
  children: ReactNode;
}) {
  const { user } = useAuth();

  if (!user || !allowedRoles.includes(user.role)) {
    return (
      <div className="mx-auto max-w-lg py-12">
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2 text-[var(--destructive)]">
              <ShieldAlert className="h-5 w-5" aria-hidden="true" />
              <CardTitle>Insufficient Permissions</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="text-sm text-[var(--muted-foreground)]">
            Your account role ({user?.role ?? 'UNKNOWN'}) does not have access to this workspace.
          </CardContent>
        </Card>
      </div>
    );
  }

  return <>{children}</>;
}
