import React, { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  Mic,
  FileText,
  Layers,
  ArrowRight,
  Zap,
  Sliders,
  Info
} from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { StepLayout } from '../components/layout/StepLayout';
import {
  PracticeMode,
  InterviewType,
  DifficultyLevel,
  CreateSessionRequestDto
} from '../types';
import { interviewService } from '../services/interview-service';
import { candidateService } from '../services/candidate-service';
import { authService } from '../services/auth-service';

export const SessionConfigPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const initialMode = (searchParams.get('mode') as PracticeMode) || 'COMBINED';
  const queryProfileId = searchParams.get('profileId') || undefined;
  const queryResumeId = searchParams.get('resumeId') || undefined;

  const [targetRole, setTargetRole] = useState('Full Stack Software Engineer');
  const [customRole, setCustomRole] = useState('');
  const [practiceMode, setPracticeMode] = useState<PracticeMode>(
    ['VOICE', 'MCQ', 'COMBINED'].includes(initialMode) ? initialMode : 'COMBINED'
  );
  const [interviewType, setInterviewType] = useState<InterviewType>('MIXED');
  const [difficulty, setDifficulty] = useState<DifficultyLevel>('ADAPTIVE');
  const [questionLimit, setQuestionLimit] = useState<number>(10);
  const [isStarting, setIsStarting] = useState(false);
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const ROLE_OPTIONS = [
    'Full Stack Software Engineer',
    'Software & AI Engineer',
    'Java Backend Developer',
    'Full-Stack Developer (Java & React)',
    'Frontend Developer (React & TypeScript)',
    'Data & Machine Learning Engineer',
    'Other / Custom Role',
  ];

  React.useEffect(() => {
    candidateService.getProfile(queryProfileId, queryResumeId).then(p => {
      if (p?.targetRole) {
        setTargetRole(p.targetRole);
      }
    });
  }, [queryProfileId, queryResumeId]);

  const handleStartSession = async () => {
    setIsStarting(true);
    try {
      const profile = await candidateService.getProfile(queryProfileId, queryResumeId);
      const finalRole = targetRole === 'Other / Custom Role' ? (customRole || 'Software Engineer') : targetRole;

      const req: CreateSessionRequestDto = {
        candidateProfileId: profile.id,
        jobDescriptionId: null,
        targetRole: finalRole,
        practiceMode,
        interviewType,
        difficulty,
        questionLimit,
      };

      const session = await interviewService.createSession(req);

      if (practiceMode === 'MCQ') {
        navigate(`/session/${session.id}/mcq`);
      } else if (practiceMode === 'VOICE') {
        navigate(`/session/${session.id}/voice`);
      } else {
        navigate(`/session/${session.id}/combined`);
      }
    } catch {
      // In case of error
    } finally {
      setIsStarting(false);
    }
  };

  return (
    <StepLayout
      currentStep={4}
      title="Configure Practice Session"
      subtitle="Customize interview mode, depth, and target competencies."
      backUrl="/job-description"
      user={currentUser}
    >
      <div className="space-y-6 text-left">
        {/* Practice Mode Selection */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center gap-2 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <Sliders className="w-5 h-5 text-teal" />
            <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">1. Select Practice Mode</h3>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {/* Voice Mode */}
            <div
              onClick={() => setPracticeMode('VOICE')}
              className={`p-5 rounded-btn border transition-all cursor-pointer ${
                practiceMode === 'VOICE'
                  ? 'border-teal bg-teal-subtle/50 dark:bg-teal/15 ring-2 ring-teal/30 shadow-soft-sm'
                  : 'border-coolGray-border dark:border-coolGray-darkBorder hover:border-coolGray-borderHover dark:hover:border-slate-600 bg-white dark:bg-surface-darkSubtle/40'
              }`}
            >
              <div className="flex items-center justify-between mb-3">
                <div className="w-10 h-10 rounded-lg bg-teal-light dark:bg-teal/20 text-teal flex items-center justify-center">
                  <Mic className="w-5 h-5" />
                </div>
                {practiceMode === 'VOICE' && <Badge variant="teal" size="sm">Selected</Badge>}
              </div>
              <h4 className="text-lg font-bold text-navy dark:text-white">Voice Interview</h4>
              <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400 mt-1.5 leading-relaxed">
                Conversational speech answering, live transcript, and rubric scoring.
              </p>
            </div>

            {/* MCQ Mode */}
            <div
              onClick={() => setPracticeMode('MCQ')}
              className={`p-5 rounded-btn border transition-all cursor-pointer ${
                practiceMode === 'MCQ'
                  ? 'border-teal bg-teal-subtle/50 dark:bg-teal/15 ring-2 ring-teal/30 shadow-soft-sm'
                  : 'border-coolGray-border dark:border-coolGray-darkBorder hover:border-coolGray-borderHover dark:hover:border-slate-600 bg-white dark:bg-surface-darkSubtle/40'
              }`}
            >
              <div className="flex items-center justify-between mb-3">
                <div className="w-10 h-10 rounded-lg bg-navy/10 dark:bg-[#121212] text-navy dark:text-teal flex items-center justify-center">
                  <FileText className="w-5 h-5 text-teal" />
                </div>
                {practiceMode === 'MCQ' && <Badge variant="teal" size="sm">Selected</Badge>}
              </div>
              <h4 className="text-lg font-bold text-navy dark:text-white">MCQ Assessment</h4>
              <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400 mt-1.5 leading-relaxed">
                Objective timed multiple-choice questions testing core CS fundamentals.
              </p>
            </div>

            {/* Combined Mode */}
            <div
              onClick={() => setPracticeMode('COMBINED')}
              className={`p-5 rounded-btn border transition-all cursor-pointer ${
                practiceMode === 'COMBINED'
                  ? 'border-teal bg-teal-subtle/50 dark:bg-teal/15 ring-2 ring-teal/30 shadow-soft-sm'
                  : 'border-coolGray-border dark:border-coolGray-darkBorder hover:border-coolGray-borderHover dark:hover:border-slate-600 bg-white dark:bg-surface-darkSubtle/40'
              }`}
            >
              <div className="flex items-center justify-between mb-3">
                <div className="w-10 h-10 rounded-lg bg-teal-subtle dark:bg-teal/20 text-teal flex items-center justify-center">
                  <Layers className="w-5 h-5" />
                </div>
                {practiceMode === 'COMBINED' && <Badge variant="teal" size="sm">Selected</Badge>}
              </div>
              <h4 className="text-lg font-bold text-navy dark:text-white">Combined Round</h4>
              <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400 mt-1.5 leading-relaxed">
                Diagnostic MCQ assessment followed by an adaptive oral voice session.
              </p>
            </div>
          </div>
        </Card>

        {/* Configuration Matrix */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {/* Target Role */}
          <Card className="space-y-3 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
            <h4 className="text-xs sm:text-[13px] font-bold text-navy dark:text-white uppercase tracking-wider">Target Engineering Role</h4>
            <select
              value={targetRole}
              onChange={(e) => setTargetRole(e.target.value)}
              className="w-full text-sm sm:text-[15px] p-3 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal font-medium"
            >
              {ROLE_OPTIONS.map((r) => (
                <option key={r} value={r}>{r}</option>
              ))}
            </select>
            {targetRole === 'Other / Custom Role' && (
              <input
                type="text"
                placeholder="Enter custom role title..."
                value={customRole}
                onChange={(e) => setCustomRole(e.target.value)}
                className="w-full text-sm sm:text-[15px] p-3 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white mt-2"
              />
            )}
          </Card>

          {/* Interview Type */}
          <Card className="space-y-3 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
            <h4 className="text-xs sm:text-[13px] font-bold text-navy dark:text-white uppercase tracking-wider">Interview Type Focus</h4>
            <div className="grid grid-cols-2 gap-2.5">
              {(['TECHNICAL', 'PROJECT_BASED', 'BEHAVIORAL', 'MIXED'] as InterviewType[]).map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => setInterviewType(t)}
                  className={`text-sm sm:text-[15px] py-2.5 px-3 rounded-btn border font-semibold transition-colors cursor-pointer text-center ${
                    interviewType === t
                      ? 'bg-navy dark:bg-[#121212] text-white border-navy dark:border-teal ring-1 ring-teal/30'
                      : 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-300 border-coolGray-border dark:border-coolGray-darkBorder hover:bg-white dark:hover:bg-slate-700'
                  }`}
                >
                  {t.replace('_', ' ')}
                </button>
              ))}
            </div>
          </Card>

          {/* Difficulty Level */}
          <Card className="space-y-3 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
            <h4 className="text-xs sm:text-[13px] font-bold text-navy dark:text-white uppercase tracking-wider">Difficulty Setting</h4>
            <div className="grid grid-cols-2 gap-2.5">
              {(['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'ADAPTIVE'] as DifficultyLevel[]).map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => setDifficulty(d)}
                  className={`text-sm sm:text-[15px] py-2.5 px-3 rounded-btn border font-semibold transition-colors cursor-pointer text-center ${
                    difficulty === d
                      ? 'bg-teal text-white border-teal shadow-teal-glow font-bold'
                      : 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-300 border-coolGray-border dark:border-coolGray-darkBorder hover:bg-white dark:hover:bg-slate-700'
                  }`}
                >
                  {d}
                </button>
              ))}
            </div>
          </Card>

          {/* Question Count */}
          <Card className="space-y-3 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
            <h4 className="text-xs sm:text-[13px] font-bold text-navy dark:text-white uppercase tracking-wider">Question Volume</h4>
            <div className="grid grid-cols-3 gap-2.5">
              {[10, 25, 50].map((count) => (
                <button
                  key={count}
                  type="button"
                  onClick={() => setQuestionLimit(count)}
                  className={`text-sm sm:text-[15px] py-2.5 px-3 rounded-btn border font-bold transition-colors cursor-pointer text-center ${
                    questionLimit === count
                      ? 'bg-navy dark:bg-[#121212] text-teal border-navy dark:border-teal ring-1 ring-teal/30'
                      : 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-300 border-coolGray-border dark:border-coolGray-darkBorder hover:bg-white dark:hover:bg-slate-700'
                  }`}
                >
                  {count} Questions
                </button>
              ))}
            </div>
          </Card>
        </div>

        {/* Dynamic Question Commitment Explanation */}
        <Card className="space-y-3 border-teal/30 dark:border-teal/30 bg-teal-subtle/30 dark:bg-teal/10 shadow-soft-sm p-5">
          <div className="flex items-center justify-between border-b border-teal/20 pb-2.5">
            <div className="flex items-center gap-2 text-teal font-bold text-sm sm:text-base">
              <Info className="w-4 h-4 text-teal" />
              <span>Your interview commitment</span>
            </div>
            <Badge variant="teal" size="sm">{questionLimit} Questions Selected</Badge>
          </div>

          <div className="space-y-2">
            <p className="text-sm sm:text-base font-bold text-navy dark:text-white">
              You will complete {questionLimit} interview questions.
            </p>

            {practiceMode === 'VOICE' && (
              <div className="space-y-1.5 text-xs sm:text-sm text-charcoal dark:text-slate-200">
                <p className="font-semibold text-teal-dark dark:text-teal">
                  {questionLimit} questions require {questionLimit} spoken or typed answers.
                </p>
                <p className="text-mutedSlate dark:text-slate-400">
                  You will speak your technical reasoning into your microphone or type in the workspace. Each response receives in-depth rubric assessment before proceeding.
                </p>
              </div>
            )}

            {practiceMode === 'MCQ' && (
              <div className="space-y-1.5 text-xs sm:text-sm text-charcoal dark:text-slate-200">
                <p className="font-semibold text-teal-dark dark:text-teal">
                  You will answer {questionLimit} multiple-choice questions.
                </p>
                <p className="text-mutedSlate dark:text-slate-400">
                  Objective timed multiple-choice questions testing core fundamentals, system architecture, and framework specifics with instant server scoring.
                </p>
              </div>
            )}

            {practiceMode === 'COMBINED' && (
              <div className="space-y-2.5 text-xs sm:text-sm">
                <p className="text-charcoal dark:text-slate-200 font-medium">
                  You have selected {questionLimit} questions. You must complete {questionLimit} questions before the interview is finished.
                </p>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 text-center pt-1">
                  <div className="p-2.5 rounded-btn bg-white dark:bg-surface-darkCard border border-teal/20">
                    <span className="text-xs text-mutedSlate dark:text-slate-400 block font-semibold">Stage 1: MCQ Diagnostic</span>
                    <span className="font-extrabold text-navy dark:text-white text-sm sm:text-base">
                      {Math.floor(questionLimit / 2)} Questions
                    </span>
                  </div>
                  <div className="p-2.5 rounded-btn bg-white dark:bg-surface-darkCard border border-teal/20">
                    <span className="text-xs text-mutedSlate dark:text-slate-400 block font-semibold">Stage 2: Voice Interview</span>
                    <span className="font-extrabold text-navy dark:text-white text-sm sm:text-base">
                      {questionLimit - Math.floor(questionLimit / 2)} Spoken Answers
                    </span>
                  </div>
                  <div className="p-2.5 rounded-btn bg-white dark:bg-surface-darkCard border border-teal/20">
                    <span className="text-xs text-mutedSlate dark:text-slate-400 block font-semibold">Total Commitment</span>
                    <span className="font-extrabold text-teal text-sm sm:text-base">
                      {questionLimit} Questions
                    </span>
                  </div>
                </div>

                <p className="text-xs text-mutedSlate dark:text-slate-400">
                  You will begin with Stage 1 (MCQ), then seamlessly transition to Stage 2 (Voice oral interview).
                </p>
              </div>
            )}
          </div>
        </Card>

        {/* Configuration Summary Pill */}
        <div className="p-4 sm:p-5 rounded-card bg-surface-subtle/80 dark:bg-surface-darkSubtle/60 border border-coolGray-border dark:border-coolGray-darkBorder flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-sm sm:text-[15px]">
          <div className="flex items-center gap-2.5 flex-wrap">
            <Zap className="w-5 h-5 text-teal" />
            <span className="font-bold text-navy dark:text-white">Ready to launch:</span>
            <span className="text-charcoal dark:text-slate-200 font-medium">
              {practiceMode} • {interviewType} • {difficulty} • {questionLimit} Questions
            </span>
          </div>
          <Badge variant="teal" size="sm">Grounding: Resume + JD</Badge>
        </div>

        {/* Action Button */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pt-4 border-t border-coolGray-border dark:border-coolGray-darkBorder">
          <Button
            variant="outline"
            size="md"
            onClick={() => navigate('/job-description')}
            className="w-full sm:w-auto text-sm sm:text-base font-semibold"
          >
            Back
          </Button>

          <Button
            variant="primary"
            size="lg"
            isLoading={isStarting}
            onClick={handleStartSession}
            rightIcon={<ArrowRight className="w-4 h-4" />}
            className="w-full sm:w-auto shadow-teal-glow font-bold text-sm sm:text-base py-3 px-8"
          >
            Start Practice Session
          </Button>
        </div>
      </div>
    </StepLayout>
  );
};
