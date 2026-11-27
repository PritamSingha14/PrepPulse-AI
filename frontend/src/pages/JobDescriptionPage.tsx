import React, { useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Briefcase, CheckCircle2, AlertTriangle, HelpCircle, ArrowRight, Sparkles } from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Input } from '../components/common/Input';
import { ProgressBar } from '../components/common/ProgressBar';
import { StepLayout } from '../components/layout/StepLayout';
import { JobMatchResultDto } from '../types';
import { candidateService } from '../services/candidate-service';
import { authService } from '../services/auth-service';

export const JobDescriptionPage: React.FC = () => {
  const [jobTitle, setJobTitle] = useState('Full Stack Software Engineer');
  const [jobText, setJobText] = useState(
    `We are looking for a Software Engineer to design, build, and deploy reliable modern applications. You will collaborate on technical architecture, implement performant backend services and intuitive user interfaces, and write clean, testable code.`
  );
  const [isAnalyzing, setIsAnalyzing] = useState(false);
  const [matchResult, setMatchResult] = useState<JobMatchResultDto | null>(null);
  const navigate = useNavigate();
  const location = useLocation();
  const currentUser = authService.getCurrentUser();

  const handleAnalyzeJob = async () => {
    if (!jobText.trim()) return;
    setIsAnalyzing(true);
    try {
      const res = await candidateService.postJobDescription(jobTitle, jobText);
      setMatchResult(res.matchResult);
    } catch {
      // Handle error gracefully
    } finally {
      setIsAnalyzing(false);
    }
  };

  const handleProceed = () => {
    navigate(`/session-config${location.search}`);
  };

  return (
    <StepLayout
      currentStep={3}
      title="Target Job Description (Optional)"
      subtitle="Compare your profile against real job requirements to tailor interview questions to your target role."
      backUrl={`/profile-review${location.search}`}
      user={currentUser}
    >
      <div className="space-y-6 text-left">
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <div className="flex items-center gap-2">
              <Briefcase className="w-5 h-5 text-teal" />
              <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Job Specification Details</h3>
            </div>
            <span className="text-sm font-semibold text-mutedSlate dark:text-slate-400">Optional Step</span>
          </div>

          <div className="space-y-3.5">
            <Input
              label="Target Job Title"
              value={jobTitle}
              onChange={(e) => setJobTitle(e.target.value)}
              placeholder="e.g. Java Backend Developer"
            />

            <div>
              <label className="block text-sm sm:text-[15px] font-semibold text-charcoal dark:text-slate-300 mb-1.5">
                Paste Job Description / Requirements
              </label>
              <textarea
                value={jobText}
                onChange={(e) => setJobText(e.target.value)}
                rows={5}
                placeholder="Paste the key qualifications, required skills, and responsibilities here..."
                className="w-full text-sm sm:text-[15px] p-3.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal focus:ring-1 focus:ring-teal leading-relaxed"
              />
            </div>

            <Button
              variant="outline"
              size="md"
              isLoading={isAnalyzing}
              onClick={handleAnalyzeJob}
              leftIcon={<Sparkles className="w-4 h-4 text-teal" />}
              className="text-sm sm:text-[15px] font-semibold py-2.5"
            >
              Analyze Skill Gap & Match Percentage
            </Button>
          </div>
        </Card>

        {/* Match Result Display */}
        {matchResult && (
          <Card className="space-y-5 border-teal/40 dark:border-teal/40 bg-white dark:bg-surface-darkCard shadow-soft-sm">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-4">
              <div>
                <span className="text-xs sm:text-[13px] font-bold uppercase tracking-wider text-mutedSlate dark:text-slate-400">
                  Profile vs Job Description Match
                </span>
                <h4 className="text-2xl sm:text-3xl font-extrabold text-navy dark:text-white mt-0.5">
                  {matchResult.matchPercentage}% Alignment
                </h4>
              </div>
              <div className="w-full sm:w-48">
                <ProgressBar
                  value={matchResult.matchPercentage}
                  color={matchResult.matchPercentage >= 70 ? 'teal' : 'warning'}
                  size="md"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {/* Evidenced Skills */}
              <div className="p-3.5 rounded-btn bg-status-success-bg/40 dark:bg-status-success-bg/20 border border-status-success/20 space-y-2">
                <div className="flex items-center gap-1.5 text-sm sm:text-[15px] font-bold text-status-success">
                  <CheckCircle2 className="w-4 h-4" />
                  <span>Evidenced in Profile ({matchResult.matchingSkills.length})</span>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  {matchResult.matchingSkills.map((s, i) => (
                    <span key={i} className="text-xs sm:text-[13px] bg-white dark:bg-surface-darkSubtle text-status-success px-3 py-1 rounded border border-status-success/20 font-medium">
                      {s}
                    </span>
                  ))}
                </div>
              </div>

              {/* Partially Evidenced */}
              <div className="p-3.5 rounded-btn bg-status-warning-bg/40 dark:bg-status-warning-bg/20 border border-status-warning/20 space-y-2">
                <div className="flex items-center gap-1.5 text-sm sm:text-[15px] font-bold text-status-warning">
                  <AlertTriangle className="w-4 h-4" />
                  <span>Partially Evidenced ({matchResult.partialSkills.length})</span>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  {matchResult.partialSkills.map((s, i) => (
                    <span key={i} className="text-xs sm:text-[13px] bg-white dark:bg-surface-darkSubtle text-status-warning px-3 py-1 rounded border border-status-warning/20 font-medium">
                      {s}
                    </span>
                  ))}
                </div>
              </div>

              {/* Missing from Resume */}
              <div className="p-3.5 rounded-btn bg-surface-subtle dark:bg-surface-darkSubtle border border-coolGray-border dark:border-coolGray-darkBorder space-y-2">
                <div className="flex items-center gap-1.5 text-sm sm:text-[15px] font-bold text-mutedSlate dark:text-slate-300">
                  <HelpCircle className="w-4 h-4" />
                  <span>Not In Resume ({matchResult.missingSkills.length})</span>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  {matchResult.missingSkills.map((s, i) => (
                    <span key={i} className="text-xs sm:text-[13px] bg-white dark:bg-surface-darkCard text-mutedSlate dark:text-slate-300 px-3 py-1 rounded border border-coolGray-border dark:border-coolGray-darkBorder font-medium">
                      {s}
                    </span>
                  ))}
                </div>
              </div>
            </div>

            {/* Preparation recommendations */}
            <div className="p-4 rounded-btn bg-surface-bg dark:bg-surface-darkSubtle/60 border border-coolGray-border dark:border-coolGray-darkBorder text-sm sm:text-[15px] text-mutedSlate dark:text-slate-300 space-y-2">
              <span className="font-bold text-charcoal dark:text-white block">Recommended Focus for Practice:</span>
              <ul className="list-disc pl-5 space-y-1">
                {matchResult.suggestedFocusTopics.map((topic, idx) => (
                  <li key={idx}>{topic}</li>
                ))}
              </ul>
            </div>
          </Card>
        )}

        {/* Actions */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pt-4 border-t border-coolGray-border dark:border-coolGray-darkBorder">
          <Button
            variant="ghost"
            size="sm"
            onClick={handleProceed}
            className="text-sm sm:text-[15px] font-medium text-mutedSlate dark:text-slate-400 hover:text-navy dark:hover:text-white"
          >
            Skip Job Description & Proceed
          </Button>

          <Button
            variant="primary"
            size="md"
            onClick={handleProceed}
            rightIcon={<ArrowRight className="w-4 h-4" />}
            className="w-full sm:w-auto shadow-teal-glow text-sm sm:text-base font-semibold py-2.5 px-6"
          >
            Configure Practice Session
          </Button>
        </div>
      </div>
    </StepLayout>
  );
};
