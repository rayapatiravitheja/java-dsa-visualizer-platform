import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminConsolePage } from '@/features/admin/AdminConsolePage';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { AiTutorDrawer } from '@/features/ai-tutor/AiTutorDrawer';
import { AnalyticsPage } from '@/features/analytics/AnalyticsPage';
import { AuthProvider } from '@/features/auth/AuthContext';
import { LoginPage } from '@/features/auth/LoginPage';
import { ProfileSettingsPage } from '@/features/auth/ProfileSettingsPage';
import { RegisterPage } from '@/features/auth/RegisterPage';
import { ProtectedRoute, RoleGuard } from '@/features/auth/RouteGuards';
import { StudentDashboardPage } from '@/features/dashboard/StudentDashboardPage';
import { InstructorStudioPage } from '@/features/instructor/InstructorStudioPage';
import { CourseDetailPage } from '@/features/learning/CourseDetailPage';
import { CoursesCatalogPage } from '@/features/learning/CoursesCatalogPage';
import { LessonViewerPage } from '@/features/learning/LessonViewerPage';
import { AssessmentPage } from '@/features/practice/AssessmentPage';
import { ChallengesCatalogPage } from '@/features/practice/ChallengesCatalogPage';
import { ChallengeWorkspacePage } from '@/features/practice/ChallengeWorkspacePage';
import { AboutPage } from '@/features/public/AboutPage';
import { LandingPage } from '@/features/public/LandingPage';
import { JavaSandboxPage } from '@/features/sandbox/JavaSandboxPage';
import { VisualizerPage } from '@/features/visualizer/VisualizerPage';
import { AppShell } from '@/shared/layout/AppShell';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

export function AppRoutes() {
  return (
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
