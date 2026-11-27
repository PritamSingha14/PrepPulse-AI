import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  History,
  Calendar,
  ArrowRight,
  FileText,
  Shield,
  CheckCircle2,
  Lock,
  UserCheck
} from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { Navbar } from '../components/layout/Navbar';
import { Footer } from '../components/layout/Footer';
import { SessionHistoryItemDto } from '../types';
import { interviewService } from '../services/interview-service';
import { authService } from '../services/auth-service';

export const HistoryPage: React.FC = () => {
  const [historyList, setHistoryList] = useState<SessionHistoryItemDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const isGuest = !currentUser || currentUser.isGuest;

  useEffect(() => {
    if (!isGuest) {
      interviewService.getHistory().then((data) => {
        setHistoryList(data);
        setIsLoading(false);
      }).catch(() => {
        setIsLoading(false);
      });
    } else {
      setIsLoading(false);
    }
  }, [isGuest]);

  return (
    <div className="min-h-screen flex flex-col bg-surface-bg dark:bg-surface-darkBg text-charcoal dark:text-slate-200 transition-colors duration-200">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:px-4 focus:py-2 focus:bg-teal focus:text-white focus:rounded-btn focus:font-semibold focus:shadow-teal-glow focus:outline-none"
      >
        Skip to main content
      </a>
      <Navbar user={currentUser} onLogout={() => window.location.reload()} />

      <main id="main-content" tabIndex={-1} className="flex-1 max-w-5xl w-full mx-auto px-4 sm:px-6 py-10 text-left outline-none">
        {/* If Guest or Unauthenticated, display dedicated, friendly login-required screen */}
        {isGuest ? (
          <div className="max-w-2xl mx-auto py-8">
            <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-lg dark:shadow-dark-card p-8 sm:p-10 text-center space-y-6">
              <div className="w-16 h-16 rounded-2xl bg-teal-light/80 dark:bg-teal/20 text-teal mx-auto flex items-center justify-center">
                <Lock className="w-8 h-8 text-teal" />
              </div>

              <div className="space-y-2">
                <Badge variant="teal" size="sm">Candidate Account Required</Badge>
                <h1 className="text-2xl sm:text-3xl font-extrabold text-navy dark:text-white tracking-tight">
                  Please sign in to view your interview history
                </h1>
                <p className="text-sm sm:text-base text-mutedSlate dark:text-slate-300 leading-relaxed max-w-lg mx-auto">
                  Guest sessions are temporary and are not saved across devices or browsers. Sign in or create a free account to automatically preserve your interview scores, benchmark progress, and personalized study roadmaps.
                </p>
              </div>

              {/* Value list */}
              <div className="p-4 sm:p-5 rounded-card bg-surface-subtle dark:bg-surface-darkSubtle border border-coolGray-border dark:border-coolGray-darkBorder text-left space-y-3">
                <div className="flex items-center gap-2 text-sm sm:text-[15px] font-bold text-navy dark:text-white">
                  <Shield className="w-4 h-4 text-teal" />
                  <span>Account Benefits:</span>
                </div>
                <ul className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-300 space-y-2.5">
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-status-success shrink-0" />
                    <span>Track technical readiness and diagnostic score trends over time</span>
                  </li>
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-status-success shrink-0" />
                    <span>Download certified evaluation summaries and study roadmaps</span>
                  </li>
                  <li className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-status-success shrink-0" />
                    <span>Access past transcripts and AI reviewer recommendations whenever you want</span>
                  </li>
                </ul>
              </div>

              {/* Action buttons */}
              <div className="flex flex-col sm:flex-row items-center justify-center gap-3.5 pt-2">
                <Button
                  variant="primary"
                  size="md"
                  onClick={() => navigate('/auth?mode=signin&redirect=/history')}
                  leftIcon={<UserCheck className="w-4 h-4" />}
                  className="w-full sm:w-auto shadow-teal-glow text-sm sm:text-base font-semibold px-6 py-2.5"
                >
                  Sign In
                </Button>
                <Button
                  variant="outline"
                  size="md"
                  onClick={() => navigate('/auth?mode=signup&redirect=/history')}
                  className="w-full sm:w-auto text-sm sm:text-base font-semibold px-6 py-2.5"
                >
                  Create Free Account
                </Button>
                <Button
                  variant="ghost"
                  size="md"
                  onClick={() => navigate('/resume-upload')}
                  className="w-full sm:w-auto text-sm sm:text-base text-mutedSlate dark:text-slate-400 hover:text-navy dark:hover:text-white"
                >
                  Continue Practising as Guest
                </Button>
              </div>
            </Card>
          </div>
        ) : (
          <>
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
              <div>
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-lg bg-teal-light dark:bg-teal/20 text-teal flex items-center justify-center">
                    <History className="w-5 h-5 text-teal" />
                  </div>
                  <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-navy dark:text-white">Interview Session History</h1>
                </div>
                <p className="text-sm sm:text-base text-mutedSlate dark:text-slate-400 mt-1">
                  Review completed sessions, examine skill breakdowns, and monitor readiness progression.
                </p>
              </div>

              <Button
                variant="primary"
                size="md"
                onClick={() => navigate('/resume-upload')}
                rightIcon={<ArrowRight className="w-4 h-4" />}
                className="shadow-teal-glow text-sm sm:text-base font-semibold py-2.5 px-6"
              >
                Launch New Session
              </Button>
            </div>

            {isLoading ? (
              <div className="py-20 text-center text-sm sm:text-base text-mutedSlate dark:text-slate-400">
                Loading session history...
              </div>
            ) : historyList.length === 0 ? (
              <Card className="text-center py-16 space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
                <div className="w-14 h-14 rounded-2xl bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-400 mx-auto flex items-center justify-center">
                  <FileText className="w-7 h-7" />
                </div>
                <div className="space-y-1">
                  <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">No Completed Sessions Yet</h3>
                  <p className="text-sm sm:text-base text-mutedSlate dark:text-slate-400 max-w-md mx-auto">
                    Start your first mock interview or MCQ assessment to generate performance analytics.
                  </p>
                </div>
                <div className="pt-2">
                  <Button
                    variant="primary"
                    size="md"
                    onClick={() => navigate('/resume-upload')}
                    className="shadow-teal-glow text-sm sm:text-base font-semibold py-2.5 px-6"
                  >
                    Start First Interview
                  </Button>
                </div>
              </Card>
            ) : (
              <div className="space-y-3.5">
                {historyList.map((item) => (
                  <Card
                    key={item.sessionId}
                    hoverable
                    onClick={() => navigate(`/session/${item.sessionId}/results`)}
                    className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4 group transition-all duration-200"
                  >
                    <div className="space-y-2">
                      <div className="flex items-center gap-2 flex-wrap">
                        <Badge variant="teal" size="sm">{item.practiceMode}</Badge>
                        <Badge variant="navy" size="sm">{item.difficulty}</Badge>
                        <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 flex items-center gap-1 ml-1 font-medium">
                          <Calendar className="w-3.5 h-3.5" />
                          {new Date(item.completedAt).toLocaleDateString()}
                        </span>
                      </div>
                      <h4 className="text-lg sm:text-xl font-bold text-navy dark:text-white group-hover:text-teal transition-colors">
                        {item.targetRole}
                      </h4>
                      <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400">
                        {item.questionCount} questions • {item.interviewType} Interview
                      </p>
                    </div>

                    <div className="flex items-center gap-6 self-end sm:self-center">
                      <div className="text-right">
                        <span className="text-xs sm:text-[13px] uppercase tracking-wider text-mutedSlate dark:text-slate-400 block font-bold">Score</span>
                        <span className="text-2xl sm:text-3xl font-extrabold text-navy dark:text-teal">{item.overallScore.toFixed(1)}%</span>
                      </div>

                      <Button
                        variant="outline"
                        size="md"
                        rightIcon={<ArrowRight className="w-3.5 h-3.5" />}
                        className="text-sm sm:text-[15px] font-semibold group-hover:border-teal group-hover:text-teal py-2 px-4"
                      >
                        View Report
                      </Button>
                    </div>
                  </Card>
                ))}
              </div>
            )}
          </>
        )}
      </main>

      <Footer />
    </div>
  );
};
