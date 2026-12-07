import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import ProtectedRoute from './routes/ProtectedRoute';
import PublicLayout from './layouts/PublicLayout';
import DashboardLayout from './layouts/DashboardLayout';

// Public
import HomePage from './pages/public/HomePage';
import AboutPage from './pages/public/AboutPage';
import CourseCataloguePage from './pages/public/CourseCataloguePage';
import CourseDetailsPage from './pages/public/CourseDetailsPage';
import LoginPage from './pages/public/LoginPage';
import RegisterPage from './pages/public/RegisterPage';
import CertificateVerifyPage from './pages/public/CertificateVerifyPage';

// Admin
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminLearnersPage from './pages/admin/AdminLearnersPage';
import AdminInstructorsPage from './pages/admin/AdminInstructorsPage';
import AdminCategoriesPage from './pages/admin/AdminCategoriesPage';
import AdminCoursesPage from './pages/admin/AdminCoursesPage';
import AdminEnrolmentsPage from './pages/admin/AdminEnrolmentsPage';
import AdminPaymentsPage from './pages/admin/AdminPaymentsPage';
import AdminPayoutsPage from './pages/admin/AdminPayoutsPage';
import AdminReportsPage from './pages/admin/AdminReportsPage';
import AdminSettingsPage from './pages/admin/AdminSettingsPage';

// Instructor
import InstructorDashboardPage from './pages/instructor/InstructorDashboardPage';
import InstructorCoursesPage from './pages/instructor/InstructorCoursesPage';
import InstructorAddCoursePage from './pages/instructor/InstructorAddCoursePage';
import InstructorEditCoursePage from './pages/instructor/InstructorEditCoursePage';
import InstructorLessonsPage from './pages/instructor/InstructorLessonsPage';
import InstructorLearnersPage from './pages/instructor/InstructorLearnersPage';
import InstructorEarningsPage from './pages/instructor/InstructorEarningsPage';
import InstructorPayoutsPage from './pages/instructor/InstructorPayoutsPage';
import InstructorProfilePage from './pages/instructor/InstructorProfilePage';

// Learner
import LearnerDashboardPage from './pages/learner/LearnerDashboardPage';
import LearnerBrowsePage from './pages/learner/LearnerBrowsePage';
import LearnerMyCoursesPage from './pages/learner/LearnerMyCoursesPage';
import LearnerCoursePage from './pages/learner/LearnerCoursePage';
import LearnerLessonViewerPage from './pages/learner/LearnerLessonViewerPage';
import LearnerProgressPage from './pages/learner/LearnerProgressPage';
import LearnerQuizPage from './pages/learner/LearnerQuizPage';
import LearnerCertificatesPage from './pages/learner/LearnerCertificatesPage';
import LearnerProfilePage from './pages/learner/LearnerProfilePage';

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            {/* Public Routes */}
            <Route element={<PublicLayout />}>
              <Route path="/" element={<HomePage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/courses" element={<CourseCataloguePage />} />
              <Route path="/courses/:id" element={<CourseDetailsPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/certificates/verify/:certificateNumber" element={<CertificateVerifyPage />} />
            </Route>

            {/* Admin Routes */}
            <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
              <Route path="/admin" element={<DashboardLayout />}>
                <Route index element={<AdminDashboardPage />} />
                <Route path="learners" element={<AdminLearnersPage />} />
                <Route path="instructors" element={<AdminInstructorsPage />} />
                <Route path="categories" element={<AdminCategoriesPage />} />
                <Route path="courses" element={<AdminCoursesPage />} />
                <Route path="enrolments" element={<AdminEnrolmentsPage />} />
                <Route path="payments" element={<AdminPaymentsPage />} />
                <Route path="payouts" element={<AdminPayoutsPage />} />
                <Route path="reports" element={<AdminReportsPage />} />
                <Route path="settings" element={<AdminSettingsPage />} />
              </Route>
            </Route>

            {/* Instructor Routes */}
            <Route element={<ProtectedRoute allowedRoles={['INSTRUCTOR']} />}>
              <Route path="/instructor" element={<DashboardLayout />}>
                <Route index element={<InstructorDashboardPage />} />
                <Route path="courses" element={<InstructorCoursesPage />} />
                <Route path="courses/new" element={<InstructorAddCoursePage />} />
                <Route path="courses/:id/edit" element={<InstructorEditCoursePage />} />
                <Route path="lessons" element={<InstructorLessonsPage />} />
                <Route path="learners" element={<InstructorLearnersPage />} />
                <Route path="earnings" element={<InstructorEarningsPage />} />
                <Route path="payouts" element={<InstructorPayoutsPage />} />
                <Route path="profile" element={<InstructorProfilePage />} />
              </Route>
            </Route>

            {/* Learner Routes */}
            <Route element={<ProtectedRoute allowedRoles={['LEARNER']} />}>
              <Route path="/learner" element={<DashboardLayout />}>
                <Route index element={<LearnerDashboardPage />} />
                <Route path="browse" element={<LearnerBrowsePage />} />
                <Route path="courses" element={<LearnerMyCoursesPage />} />
                <Route path="courses/:courseId" element={<LearnerCoursePage />} />
                <Route path="courses/:courseId/lessons/:lessonId" element={<LearnerLessonViewerPage />} />
                <Route path="courses/:courseId/quizzes" element={<LearnerQuizPage />} />
                <Route path="progress" element={<LearnerProgressPage />} />
                <Route path="quizzes" element={<LearnerQuizPage />} />
                <Route path="certificates" element={<LearnerCertificatesPage />} />
                <Route path="profile" element={<LearnerProfilePage />} />
              </Route>
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
