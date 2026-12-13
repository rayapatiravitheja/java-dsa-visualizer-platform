import { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { AiTutorDrawer } from '@/features/ai-tutor/AiTutorDrawer';
import { AuthProvider } from '@/features/auth/AuthContext';
import { LoginPage } from '@/features/auth/LoginPage';
import { RegisterPage } from '@/features/auth/RegisterPage';
import { ProtectedRoute, RoleGuard } from '@/features/auth/RouteGuards';
import { AboutPage } from '@/features/public/AboutPage';
import { LandingPage } from '@/features/public/LandingPage';
import { AppShell } from '@/shared/layout/AppShell';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

const AdminConsolePage = lazy(() =>
  import('@/features/admin/AdminConsolePage').then((m) => ({ default: m.AdminConsolePage })),
);
const AnalyticsPage = lazy(() =>
  import('@/features/analytics/AnalyticsPage').then((m) => ({ default: m.AnalyticsPage })),
);
const ProfileSettingsPage = lazy(() =>
  import('@/features/auth/ProfileSettingsPage').then((m) => ({ default: m.ProfileSettingsPage })),
);
const StudentDashboardPage = lazy(() =>
  import('@/features/dashboard/StudentDashboardPage').then((m) => ({
    default: m.StudentDashboardPage,
  })),
);
const InstructorStudioPage = lazy(() =>
  import('@/features/instructor/InstructorStudioPage').then((m) => ({
    default: m.InstructorStudioPage,
  })),
);
const CourseDetailPage = lazy(() =>
  import('@/features/learning/CourseDetailPage').then((m) => ({ default: m.CourseDetailPage })),
);
const CoursesCatalogPage = lazy(() =>
  import('@/features/learning/CoursesCatalogPage').then((m) => ({ default: m.CoursesCatalogPage })),
);
const LessonViewerPage = lazy(() =>
  import('@/features/learning/LessonViewerPage').then((m) => ({ default: m.LessonViewerPage })),
);
const AssessmentPage = lazy(() =>
  import('@/features/practice/AssessmentPage').then((m) => ({ default: m.AssessmentPage })),
);
const ChallengesCatalogPage = lazy(() =>
  import('@/features/practice/ChallengesCatalogPage').then((m) => ({
    default: m.ChallengesCatalogPage,
  })),
);
const ChallengeWorkspacePage = lazy(() =>
  import('@/features/practice/ChallengeWorkspacePage').then((m) => ({
    default: m.ChallengeWorkspacePage,
  })),
);
const JavaSandboxPage = lazy(() =>
  import('@/features/sandbox/JavaSandboxPage').then((m) => ({ default: m.JavaSandboxPage })),
);
const VisualizerPage = lazy(() =>
  import('@/features/visualizer/VisualizerPage').then((m) => ({ default: m.VisualizerPage })),
);

function RouteLoadingFallback() {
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

export function AppRoutes() {
  return (
    <Suspense fallback={<RouteLoadingFallback />}>
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        <Route
          element={
            <ProtectedRoute>
              <AppShell tutorDrawer={<AiTutorDrawer />} />
            </ProtectedRoute>
          }
        >
          <Route path="/dashboard" element={<StudentDashboardPage />} />
          <Route path="/courses" element={<CoursesCatalogPage />} />
          <Route path="/courses/:slug" element={<CourseDetailPage />} />
          <Route path="/lessons/:slug" element={<LessonViewerPage />} />
          <Route path="/visualizer" element={<VisualizerPage />} />
          <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          <Route path="/ds-lab" element={<VisualizerPage dsLabDefault />} />
          <Route path="/sandbox" element={<JavaSandboxPage />} />
          <Route path="/challenges" element={<ChallengesCatalogPage />} />
          <Route path="/challenges/:slug" element={<ChallengeWorkspacePage />} />
          <Route path="/assessments/:slug" element={<AssessmentPage />} />
          <Route path="/analytics" element={<AnalyticsPage />} />
          <Route path="/settings/profile" element={<ProfileSettingsPage />} />

          <Route
            path="/instructor"
            element={
              <RoleGuard allowedRoles={['INSTRUCTOR', 'ADMIN']}>
                <InstructorStudioPage />
              </RoleGuard>
            }
          />
          <Route
            path="/admin"
            element={
              <RoleGuard allowedRoles={['ADMIN']}>
                <AdminConsolePage />
              </RoleGuard>
            }
          />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  );
}

export function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <AiTutorProvider>
          <BrowserRouter>
            <AppRoutes />
          </BrowserRouter>
        </AiTutorProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}

export default App;
