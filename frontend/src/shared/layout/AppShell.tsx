import { Suspense, useState, type ReactNode } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  BookOpen,
  Bot,
  Code2,
  Cpu,
  FlaskConical,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  Settings,
  Shield,
  Sun,
  Terminal,
  Trophy,
} from 'lucide-react';
import { useAiTutor } from '@/features/ai-tutor/aiTutorContextValue';
import { useAuth } from '@/features/auth/authContextValue';
import { cn } from '@/lib/utils';
import { useTheme } from '@/shared/theme/themeContextValue';
import { Badge } from '@/shared/ui/Badge';
import { Button } from '@/shared/ui/Button';
import { Drawer } from '@/shared/ui/Drawer';

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
}

const STUDENT_LINKS: NavItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/courses', label: 'Courses & Lessons', icon: BookOpen },
  { to: '/visualizer', label: 'Algorithm Visualizer', icon: Cpu },
  { to: '/ds-lab', label: 'DS Laboratory', icon: FlaskConical },
  { to: '/sandbox', label: 'Java Sandbox', icon: Terminal },
  { to: '/challenges', label: 'Coding Challenges', icon: Trophy },
  { to: '/analytics', label: 'Mastery Analytics', icon: BarChart3 },
];

export function RouteLoadingFallback() {
  return (
    <div
      role="status"
      aria-label="Loading workspace"
      className="flex min-h-[240px] items-center justify-center p-6 text-sm text-[var(--muted-foreground)]"
    >
      Loading workspace...
    </div>
  );
}

export function AppShell({ tutorDrawer }: { tutorDrawer?: ReactNode }) {
  const { user, logout } = useAuth();
  const { resolvedTheme, toggleTheme } = useTheme();
  const { openTutor } = useAiTutor();
  const navigate = useNavigate();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  const renderLinks = (onNavigate?: () => void) => (
    <div className="space-y-6">
      <div className="space-y-1">
        <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-[var(--muted-foreground)]">
          Learning
        </p>
        {STUDENT_LINKS.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={onNavigate}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-2.5 rounded-md px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-[var(--primary)] text-[var(--primary-foreground)]'
                    : 'text-[var(--muted-foreground)] hover:bg-[var(--muted)] hover:text-[var(--foreground)]',
                )
              }
            >
              <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </div>

      {user && (user.role === 'INSTRUCTOR' || user.role === 'ADMIN') ? (
        <div className="space-y-1">
          <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-[var(--muted-foreground)]">
            Authoring
          </p>
          <NavLink
            to="/instructor"
            onClick={onNavigate}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-2.5 rounded-md px-3 py-2 text-sm font-medium transition-colors',
                isActive
                  ? 'bg-[var(--primary)] text-[var(--primary-foreground)]'
                  : 'text-[var(--muted-foreground)] hover:bg-[var(--muted)] hover:text-[var(--foreground)]',
              )
            }
          >
            <GraduationCap className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>Instructor Studio</span>
          </NavLink>
        </div>
      ) : null}

      {user && user.role === 'ADMIN' ? (
        <div className="space-y-1">
          <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-[var(--muted-foreground)]">
            Governance
          </p>
          <NavLink
            to="/admin"
            onClick={onNavigate}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-2.5 rounded-md px-3 py-2 text-sm font-medium transition-colors',
                isActive
                  ? 'bg-[var(--primary)] text-[var(--primary-foreground)]'
                  : 'text-[var(--muted-foreground)] hover:bg-[var(--muted)] hover:text-[var(--foreground)]',
              )
            }
          >
            <Shield className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>Admin Console</span>
          </NavLink>
        </div>
      ) : null}

      <div className="border-t border-[var(--border)] pt-4">
        <NavLink
          to="/settings/profile"
          onClick={onNavigate}
          className={({ isActive }) =>
            cn(
              'flex items-center gap-2.5 rounded-md px-3 py-2 text-sm font-medium transition-colors',
              isActive
                ? 'bg-[var(--primary)] text-[var(--primary-foreground)]'
                : 'text-[var(--muted-foreground)] hover:bg-[var(--muted)] hover:text-[var(--foreground)]',
            )
          }
        >
          <Settings className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>Profile &amp; Settings</span>
        </NavLink>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen flex-col bg-[var(--background)] text-[var(--foreground)]">
      <header className="sticky top-0 z-30 flex h-14 items-center justify-between border-b border-[var(--border)] bg-[var(--card)] px-4 lg:px-6">
        <div className="flex items-center gap-3">
          <Button
            variant="ghost"
            size="icon"
            className="lg:hidden"
            aria-label="Open navigation menu"
            onClick={() => setMobileMenuOpen(true)}
          >
            <Menu className="h-5 w-5" />
          </Button>
          <Link to="/dashboard" className="flex items-center gap-2 font-semibold">
            <Code2 className="h-5 w-5 text-[var(--primary)]" aria-hidden="true" />
            <span>AlgoViz Java</span>
          </Link>
        </div>

        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() =>
              openTutor({ mode: 'EXPLAIN_ALGORITHM', contextLabel: 'General DSA Study' })
            }
          >
            <Bot className="h-4 w-4 text-[var(--accent)]" aria-hidden="true" />
            <span className="hidden sm:inline">AI Tutor</span>
          </Button>

          <Button
            variant="ghost"
            size="icon"
            onClick={toggleTheme}
            aria-label={resolvedTheme === 'DARK' ? 'Switch to light theme' : 'Switch to dark theme'}
          >
            {resolvedTheme === 'DARK' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
          </Button>

          {user ? (
            <div className="hidden items-center gap-2 border-l border-[var(--border)] pl-3 sm:flex">
              <Link to="/settings/profile" className="text-sm font-medium hover:underline">
                {user.displayName}
              </Link>
              <Badge variant="outline">{user.role}</Badge>
            </div>
          ) : null}

          <Button variant="ghost" size="sm" onClick={handleLogout} aria-label="Log out">
            <LogOut className="h-4 w-4" aria-hidden="true" />
            <span className="hidden md:inline">Logout</span>
          </Button>
        </div>
      </header>

      <div className="flex flex-1">
        <aside
          aria-label="Workspace navigation"
          className="hidden w-60 shrink-0 border-r border-[var(--border)] bg-[var(--card)] p-4 lg:block"
        >
          <nav>{renderLinks()}</nav>
        </aside>

        <main className="min-w-0 flex-1 p-4 sm:p-6">
          <Suspense fallback={<RouteLoadingFallback />}>
            <Outlet />
          </Suspense>
        </main>
      </div>

      <Drawer
        open={mobileMenuOpen}
        title="Navigation"
        side="left"
        onClose={() => setMobileMenuOpen(false)}
      >
        <nav>{renderLinks(() => setMobileMenuOpen(false))}</nav>
      </Drawer>

      {tutorDrawer}
    </div>
  );
}
