import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Check } from 'lucide-react';
import { Navbar } from './Navbar';
import { Footer } from './Footer';

export interface StepLayoutProps {
  currentStep: number;
  totalSteps?: number;
  title: string;
  subtitle: string;
  children: React.ReactNode;
  backUrl?: string;
  user?: { fullName: string; isGuest: boolean } | null;
  onLogout?: () => void;
}

const STEPS = [
  { step: 1, label: 'Resume' },
  { step: 2, label: 'Profile' },
  { step: 3, label: 'Target Job' },
  { step: 4, label: 'Config' },
  { step: 5, label: 'Practice' },
  { step: 6, label: 'Results' },
];

export const StepLayout: React.FC<StepLayoutProps> = ({
  currentStep,
  title,
  subtitle,
  children,
  backUrl,
  user,
  onLogout,
}) => {
  const navigate = useNavigate();

  return (
    <div className="min-h-screen flex flex-col bg-surface-bg dark:bg-[#000000] text-charcoal dark:text-white transition-colors duration-200">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:px-4 focus:py-2 focus:bg-teal dark:focus:bg-[#00DC82] focus:text-white dark:focus:text-[#000000] focus:rounded-btn focus:font-semibold focus:shadow-teal-glow focus:outline-none"
      >
        Skip to main content
      </a>
      <Navbar user={user} onLogout={onLogout} />

      {/* Stepper Bar */}
      <nav aria-label="Assessment progress steps" className="bg-white dark:bg-[#0A0A0A] border-b border-coolGray-border dark:border-white/[0.08] py-4 transition-colors">
        <div className="max-w-4xl mx-auto px-4 sm:px-6">
          <div className="flex items-center justify-between">
            {STEPS.map((s, idx) => {
              const isPassed = s.step < currentStep;
              const isCurrent = s.step === currentStep;

              return (
                <React.Fragment key={s.step}>
                  <div className="flex items-center gap-2.5">
                    <div
                      aria-current={isCurrent ? 'step' : undefined}
                      className={`w-8 h-8 rounded-full flex items-center justify-center text-[13px] font-bold transition-all ${
                        isPassed
                          ? 'bg-status-success dark:bg-[#00DC82] text-white dark:text-[#000000]'
                          : isCurrent
                          ? 'bg-navy dark:bg-[#121212] text-teal dark:text-[#00DC82] ring-4 ring-teal/20 dark:ring-[#00DC82]/30 font-bold'
                          : 'bg-surface-subtle dark:bg-[#0F0F0F] text-mutedSlate dark:text-[#A1A1AA] border border-coolGray-border dark:border-white/[0.08]'
                      }`}
                    >
                      {isPassed ? <Check className="w-4 h-4" /> : s.step}
                    </div>
                    <span
                      className={`text-[13px] sm:text-sm font-medium hidden sm:inline ${
                        isCurrent
                          ? 'text-navy dark:text-white font-semibold'
                          : isPassed
                          ? 'text-charcoal dark:text-[#CBD5E1]'
                          : 'text-mutedSlate dark:text-[#A1A1AA]'
                      }`}
                    >
                      {s.label}
                    </span>
                  </div>
                  {idx < STEPS.length - 1 && (
                    <div
                      className={`flex-1 h-0.5 mx-2 transition-colors ${
                        isPassed ? 'bg-status-success dark:bg-[#00DC82]' : 'bg-coolGray-border dark:bg-white/[0.08]'
                      }`}
                    />
                  )}
                </React.Fragment>
              );
            })}
          </div>
        </div>
      </nav>

      {/* Main Content Area */}
      <main id="main-content" tabIndex={-1} className="flex-1 max-w-4xl w-full mx-auto px-4 sm:px-6 py-8 outline-none">
        {/* Navigation & Header */}
        <div className="mb-6">
          {backUrl && (
            <button
              onClick={() => navigate(backUrl)}
              className="inline-flex items-center gap-1.5 text-xs sm:text-sm font-medium text-mutedSlate dark:text-[#94A3B8] hover:text-navy dark:hover:text-[#00DC82] mb-4 group transition-colors cursor-pointer"
            >
              <ArrowLeft className="w-4 h-4 group-hover:-translate-x-0.5 transition-transform" />
              <span>Back to previous step</span>
            </button>
          )}

          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
            <div>
              <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-navy dark:text-white">{title}</h1>
              <p className="text-sm sm:text-base text-mutedSlate dark:text-[#94A3B8] mt-1">{subtitle}</p>
            </div>
            <div className="text-xs sm:text-sm font-medium px-3.5 py-1.5 bg-surface-subtle dark:bg-[#0A0A0A] border border-coolGray-border dark:border-white/[0.08] rounded-full text-mutedSlate dark:text-[#A1A1AA] self-start sm:self-center">
              Step {currentStep} of {STEPS.length}
            </div>
          </div>
        </div>

        {/* Content Box */}
        {children}
      </main>

      <Footer />
    </div>
  );
};
