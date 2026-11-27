import { createBrowserRouter, Navigate } from 'react-router-dom';
import { LandingPage } from '../pages/LandingPage';
import { AuthPage } from '../pages/AuthPage';
import { ResumeUploadPage } from '../pages/ResumeUploadPage';
import { ProfileReviewPage } from '../pages/ProfileReviewPage';
import { JobDescriptionPage } from '../pages/JobDescriptionPage';
import { SessionConfigPage } from '../pages/SessionConfigPage';
import { McqAssessmentPage } from '../pages/McqAssessmentPage';
import { VoiceInterviewPage } from '../pages/VoiceInterviewPage';
import { CombinedPracticePage } from '../pages/CombinedPracticePage';
import { ResultsDashboardPage } from '../pages/ResultsDashboardPage';
import { HistoryPage } from '../pages/HistoryPage';

export const router = createBrowserRouter([
  {
    path: '/',
    element: <LandingPage />,
  },
  {
    path: '/auth',
    element: <AuthPage />,
  },
  {
    path: '/resume-upload',
    element: <ResumeUploadPage />,
  },
  {
    path: '/profile-review',
    element: <ProfileReviewPage />,
  },
  {
    path: '/job-description',
    element: <JobDescriptionPage />,
  },
  {
    path: '/session-config',
    element: <SessionConfigPage />,
  },
  {
    path: '/session/:sessionId/mcq',
    element: <McqAssessmentPage />,
  },
  {
    path: '/session/:sessionId/voice',
    element: <VoiceInterviewPage />,
  },
  {
    path: '/session/:sessionId/combined',
    element: <CombinedPracticePage />,
  },
  {
    path: '/session/:sessionId/results',
    element: <ResultsDashboardPage />,
  },
  {
    path: '/history',
    element: <HistoryPage />,
  },
  {
    path: '*',
    element: <Navigate to="/" replace />,
  },
]);
