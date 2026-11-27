import React, { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Clock,
  ArrowRight,
  ChevronRight,
  Award,
  SkipForward,
  AlertCircle,
  RotateCcw,
  Mic,
  HelpCircle
} from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { ProgressBar } from '../components/common/ProgressBar';
import { StepLayout } from '../components/layout/StepLayout';
import { PublicQuestionDto, AnswerEvaluationResponseDto, QuestionOptionDto } from '../types';
import { interviewService } from '../services/interview-service';
import { authService } from '../services/auth-service';

export const McqAssessmentPage: React.FC = () => {
  const { sessionId } = useParams<{ sessionId: string }>();
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const [question, setQuestion] = useState<PublicQuestionDto | null>(null);
  const [selectedOption, setSelectedOption] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isAdvancing, setIsAdvancing] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [lastFeedback, setLastFeedback] = useState<AnswerEvaluationResponseDto | null>(null);
  const [elapsedSeconds, setElapsedSeconds] = useState<number>(0);

  // Normalizes options from question regardless of key name or format
  const extractOptions = useCallback((q: PublicQuestionDto | null): QuestionOptionDto[] => {
    if (!q) return [];
    const raw = q.options ?? (q as any).choices ?? (q as any).answers ?? (q as any).optionList;
    if (!raw) return [];

    if (Array.isArray(raw)) {
      return raw.map((opt: any, idx: number) => {
        if (typeof opt === 'string') {
          return { id: String.fromCharCode(65 + idx), text: opt };
        }
        return {
          id: opt.id ?? opt.key ?? String.fromCharCode(65 + idx),
          text: opt.text ?? opt.label ?? opt.value ?? String(opt),
        };
      });
    }

    if (typeof raw === 'string') {
      try {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed)) return extractOptions({ ...q, options: parsed });
      } catch {}
    }

    return [];
  }, []);

  const loadQuestion = useCallback(async () => {
    if (!sessionId) return;
    setIsLoading(true);
    setLoadError(null);
    try {
      const q = await interviewService.getCurrentQuestion(sessionId);
      if (!q) {
        navigate(`/session/${sessionId}/results`);
      } else {
        setQuestion(q);
        setSelectedOption(null);
        setLastFeedback(null);
        setElapsedSeconds(0);
      }
    } catch (err: any) {
      setLoadError(err.message || 'Unable to load question from the server.');
    } finally {
      setIsLoading(false);
    }
  }, [sessionId, navigate]);

  useEffect(() => {
    loadQuestion();
  }, [loadQuestion]);

  // Question Timer
  useEffect(() => {
    if (isLoading || !!lastFeedback) return;
    const timer = setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);
    return () => clearInterval(timer);
  }, [isLoading, lastFeedback]);

  const formatTimer = (totalSeconds: number) => {
    const mins = Math.floor(totalSeconds / 60);
    const secs = totalSeconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  const handleSubmitAnswer = async () => {
    if (!sessionId || !question || !selectedOption || isSubmitting || isAdvancing) return;
    setIsSubmitting(true);
    try {
      const evalResponse = await interviewService.submitAnswer(sessionId, {
        questionId: question.id,
        selectedOptionId: selectedOption,
        answerDurationSeconds: elapsedSeconds,
      });

      setLastFeedback(evalResponse);
    } catch (err: any) {
      console.error('Answer submission failed:', err);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSkipQuestion = async () => {
    if (!sessionId || !question || isSubmitting || isAdvancing) return;
    setIsAdvancing(true);
    try {
      const skipRes = await interviewService.skipQuestion(sessionId, question.id, elapsedSeconds);
      if (skipRes.isSessionComplete) {
        navigate(`/session/${sessionId}/results`);
      } else {
        await loadQuestion();
      }
    } catch (err: any) {
      console.error('Failed to skip question:', err);
    } finally {
      setIsAdvancing(false);
    }
  };

  const handleNextOrFinish = async () => {
    if (!lastFeedback || !sessionId || isAdvancing) return;
    setIsAdvancing(true);
    try {
      if (lastFeedback.isSessionComplete) {
        navigate(`/session/${sessionId}/results`);
      } else {
        await loadQuestion();
      }
    } finally {
      setIsAdvancing(false);
    }
  };

  if (isLoading) {
    return (
      <StepLayout
        currentStep={5}
        title="MCQ Technical Assessment"
        subtitle="Loading question from server..."
        user={currentUser}
      >
        <div className="py-20 text-center text-sm text-mutedSlate dark:text-slate-400 flex flex-col items-center gap-3">
          <div className="w-8 h-8 rounded-full border-2 border-teal border-t-transparent animate-spin" />
          <span>Retrieving question and answer choices from server...</span>
        </div>
      </StepLayout>
    );
  }

  if (loadError || !question) {
    return (
      <StepLayout
        currentStep={5}
        title="MCQ Technical Assessment"
        subtitle="Unable to load question."
        user={currentUser}
      >
        <Card className="py-12 text-center space-y-4 border-status-error/30 bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <AlertCircle className="w-10 h-10 text-status-error mx-auto" />
          <div className="space-y-1">
            <h3 className="text-base sm:text-lg font-bold text-navy dark:text-white">Question Retrieval Failed</h3>
            <p className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 max-w-md mx-auto">
              {loadError || 'The requested question was not found in the active session.'}
            </p>
          </div>
          <div className="flex items-center justify-center gap-3 pt-2">
            <Button
              variant="outline"
              size="sm"
              onClick={loadQuestion}
              leftIcon={<RotateCcw className="w-3.5 h-3.5" />}
              className="text-xs sm:text-sm font-semibold"
            >
              Retry Loading
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={() => navigate(`/session/${sessionId}/results`)}
              className="text-xs sm:text-sm font-semibold shadow-teal-glow"
            >
              View Results
            </Button>
          </div>
        </Card>
      </StepLayout>
    );
  }

  const options = extractOptions(question);
  const isNonMcqInCombined = question.questionType !== 'MCQ' && options.length === 0;
  const progressPercent = ((question.sequenceNumber - 1) / question.totalQuestions) * 100;

  return (
    <StepLayout
      currentStep={5}
      title="MCQ Technical Assessment"
      subtitle="Select the best answer for each question. Answers are scored server-side against authoritative benchmarks."
      user={currentUser}
    >
      <div className="space-y-6 text-left">
        {/* Top Status Bar */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 p-4 rounded-card bg-white dark:bg-surface-darkCard border border-coolGray-border dark:border-coolGray-darkBorder shadow-soft-sm">
          <div className="flex items-center gap-3.5">
            <div className="w-10 h-10 rounded-lg bg-navy dark:bg-[#121212] text-teal flex items-center justify-center font-bold text-base">
              #{question.sequenceNumber}
            </div>
            <div>
              <span className="text-xs sm:text-[13px] font-bold uppercase text-mutedSlate dark:text-slate-400 tracking-wider">
                Question {question.sequenceNumber} of {question.totalQuestions}
              </span>
              <h3 className="text-base sm:text-lg font-bold text-navy dark:text-white flex items-center gap-2 mt-0.5">
                <span>{question.category}</span>
                <Badge variant="teal" size="sm">{question.difficulty}</Badge>
                {question.questionType !== 'MCQ' && (
                  <Badge variant="navy" size="sm">{question.questionType}</Badge>
                )}
              </h3>
            </div>
          </div>

          <div className="flex items-center gap-4">
            <div className="flex items-center gap-2 text-sm sm:text-base font-mono font-bold text-mutedSlate dark:text-slate-300 bg-surface-subtle dark:bg-surface-darkSubtle px-3.5 py-1.5 rounded-full border border-coolGray-border dark:border-coolGray-darkBorder">
              <Clock className="w-4 h-4 text-teal" />
              <span>{formatTimer(elapsedSeconds)}</span>
            </div>
            <div className="w-32 hidden sm:block">
              <ProgressBar value={progressPercent} color="teal" size="sm" showPercent={false} />
            </div>
          </div>
        </div>

        {/* Main Question Card */}
        <Card className="space-y-6 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs sm:text-[13px] font-bold uppercase tracking-wider text-teal">
                Technical Question
              </span>
              <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-semibold">
                Topic: {question.category}
              </span>
            </div>
            <p className="text-lg sm:text-2xl font-bold text-navy dark:text-white leading-relaxed">
              {question.questionText}
            </p>
          </div>

          {/* Options Display Area */}
          {options.length > 0 ? (
            <div className="space-y-3" role="radiogroup" aria-label="Answer options">
              {options.map((opt) => {
                const isSelected = selectedOption === opt.id;
                const feedback = lastFeedback?.feedback;
                const isCorrectOpt = feedback?.correctOptionId === opt.id;
                const isCandidateChoice = lastFeedback && isSelected;

                let optionClasses = 'border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle/50 hover:border-coolGray-borderHover dark:hover:border-slate-500 hover:shadow-soft-sm text-charcoal dark:text-slate-200';
                if (isSelected && !lastFeedback) {
                  optionClasses = 'border-teal bg-teal-subtle/50 dark:bg-teal/15 ring-2 ring-teal/30 dark:ring-teal/40 shadow-soft-sm text-navy dark:text-white';
                } else if (lastFeedback) {
                  if (isCorrectOpt) {
                    optionClasses = 'border-status-success bg-status-success-bg/70 dark:bg-status-success-bg/30 text-status-success font-semibold';
                  } else if (isCandidateChoice && !isCorrectOpt) {
                    optionClasses = 'border-status-error bg-status-error-bg/70 dark:bg-status-error-bg/30 text-status-error';
                  } else {
                    optionClasses = 'opacity-50 border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/30 dark:bg-surface-darkSubtle/20 text-mutedSlate dark:text-slate-400';
                  }
                }

                return (
                  <label
                    key={opt.id}
                    role="radio"
                    aria-checked={isSelected}
                    tabIndex={!lastFeedback && !isAdvancing ? 0 : -1}
                    onKeyDown={(e) => {
                      if (e.key === ' ' || e.key === 'Enter') {
                        e.preventDefault();
                        if (!lastFeedback && !isAdvancing) setSelectedOption(opt.id);
                      }
                    }}
                    onClick={() => !lastFeedback && !isAdvancing && setSelectedOption(opt.id)}
                    className={`p-4 rounded-btn border transition-all flex items-start gap-3.5 cursor-pointer select-none focus-visible:ring-2 focus-visible:ring-teal focus-visible:outline-none focus-visible:ring-offset-2 dark:focus-visible:ring-offset-surface-darkCard ${optionClasses}`}
                  >
                    {/* Selectable Radio Indicator */}
                    <div className="flex items-center pt-0.5 shrink-0">
                      <input
                        type="radio"
                        name={`question-${question.id}-options`}
                        value={opt.id}
                        checked={isSelected}
                        disabled={!!lastFeedback || isAdvancing}
                        onChange={() => !lastFeedback && !isAdvancing && setSelectedOption(opt.id)}
                        className="sr-only"
                      />
                      <div
                        className={`w-5 h-5 rounded-full border flex items-center justify-center transition-all ${
                          isSelected && !lastFeedback
                            ? 'border-teal bg-teal text-white'
                            : isCorrectOpt && lastFeedback
                            ? 'border-status-success bg-status-success text-white'
                            : isCandidateChoice && !isCorrectOpt
                            ? 'border-status-error bg-status-error text-white'
                            : 'border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-400'
                        }`}
                      >
                        {isSelected && !lastFeedback ? (
                          <div className="w-2 h-2 rounded-full bg-white" />
                        ) : isCorrectOpt && lastFeedback ? (
                          <div className="w-2 h-2 rounded-full bg-white" />
                        ) : (
                          <span className="text-[10px] font-bold">{opt.id}</span>
                        )}
                      </div>
                    </div>

                    {/* Option Text with identifier */}
                    <div className="flex-1 text-sm sm:text-base font-medium leading-relaxed">
                      <span className="font-bold text-navy dark:text-white mr-2.5">{opt.id}.</span>
                      <span>{opt.text}</span>
                    </div>
                  </label>
                );
              })}
            </div>
          ) : isNonMcqInCombined ? (
            /* Stage Transition Fallback when in Combined Practice */
            <div className="p-6 rounded-btn border border-teal/30 dark:border-teal/30 bg-teal-subtle/40 dark:bg-teal/10 text-center space-y-4">
              <div className="w-12 h-12 rounded-full bg-teal text-white mx-auto flex items-center justify-center shadow-soft-sm">
                <Mic className="w-6 h-6" />
              </div>
              <div className="space-y-1.5">
                <Badge variant="teal" size="sm">Stage 1 MCQ Diagnostic Finished</Badge>
                <h4 className="text-lg sm:text-xl font-bold text-navy dark:text-white">
                  Stage 2: Voice Mock Interview
                </h4>
                <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-300 max-w-lg mx-auto leading-relaxed">
                  You have completed the multiple-choice written questions. This question is an oral interview inquiry. You can answer via voice or skip to results.
                </p>
              </div>
              <div className="flex items-center justify-center gap-3 pt-2">
                <Button
                  variant="primary"
                  size="md"
                  onClick={() => navigate(`/session/${sessionId}/voice`)}
                  rightIcon={<ArrowRight className="w-4 h-4" />}
                  className="shadow-teal-glow text-sm sm:text-base font-semibold py-2.5 px-6"
                >
                  Enter Voice Interview Stage
                </Button>
                <Button
                  variant="outline"
                  size="md"
                  onClick={handleSkipQuestion}
                  leftIcon={<SkipForward className="w-4 h-4" />}
                  className="text-sm sm:text-base font-medium py-2.5 px-5"
                >
                  Skip Question
                </Button>
              </div>
            </div>
          ) : (
            /* Empty Options Warning & Recovery */
            <div className="p-6 rounded-btn border border-status-warning/30 bg-status-warning-bg/40 dark:bg-status-warning-bg/20 text-center space-y-3">
              <HelpCircle className="w-8 h-8 text-status-warning mx-auto" />
              <div className="space-y-1">
                <h4 className="text-base sm:text-lg font-bold text-navy dark:text-white">No Answer Choices Provided</h4>
                <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400 max-w-md mx-auto">
                  This question does not have formatted multiple-choice options. You can skip this question to advance the assessment.
                </p>
              </div>
              <div className="flex items-center justify-center gap-3 pt-2">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={loadQuestion}
                  leftIcon={<RotateCcw className="w-3.5 h-3.5" />}
                  className="text-sm font-semibold"
                >
                  Retry Loading
                </Button>
                <Button
                  variant="primary"
                  size="sm"
                  onClick={handleSkipQuestion}
                  leftIcon={<SkipForward className="w-3.5 h-3.5" />}
                  className="text-sm font-semibold shadow-teal-glow"
                >
                  Skip This Question
                </Button>
              </div>
            </div>
          )}

          {/* Inline Feedback Banner when answered */}
          {lastFeedback?.feedback && (
            <div
              className={`p-4 sm:p-5 rounded-btn border space-y-2 text-sm sm:text-base animate-in fade-in-0 duration-200 ${
                lastFeedback.score === 100
                  ? 'bg-status-success-bg dark:bg-status-success-bg/20 border-status-success/30 text-status-success'
                  : 'bg-status-warning-bg dark:bg-status-warning-bg/20 border-status-warning/30 text-status-warning'
              }`}
            >
              <div className="flex items-center justify-between font-bold">
                <span className="flex items-center gap-1.5">
                  <Award className="w-4 h-4" />
                  {lastFeedback.score === 100 ? 'Correct Answer (+100 pts)' : 'Incorrect Selection'}
                </span>
                <span className="text-xs sm:text-sm font-semibold">Rubric: MCQ Precision</span>
              </div>
              <p className="text-charcoal dark:text-slate-200 leading-relaxed font-normal">
                {lastFeedback.feedback.explanation}
              </p>
            </div>
          )}

          {/* Submission and Progression Actions */}
          <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pt-4 border-t border-coolGray-border dark:border-coolGray-darkBorder">
            <span className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400">
              {!lastFeedback
                ? 'Select an option and submit, or skip to move to the next question.'
                : lastFeedback.isSessionComplete
                ? 'All questions completed. Proceed to review results.'
                : 'Review the explanation and continue to the next question.'}
            </span>

            <div className="flex items-center gap-3 w-full sm:w-auto justify-end">
              {!lastFeedback ? (
                <>
                  <Button
                    variant="outline"
                    size="md"
                    type="button"
                    disabled={isSubmitting || isAdvancing}
                    onClick={handleSkipQuestion}
                    leftIcon={<SkipForward className="w-4 h-4" />}
                    className="text-sm sm:text-base font-semibold py-2.5 px-5"
                  >
                    Skip Question
                  </Button>

                  <Button
                    variant="primary"
                    size="md"
                    type="button"
                    disabled={!selectedOption || isSubmitting || isAdvancing}
                    isLoading={isSubmitting}
                    onClick={handleSubmitAnswer}
                    rightIcon={<ChevronRight className="w-4 h-4" />}
                    className="text-sm sm:text-base font-bold shadow-teal-glow py-2.5 px-6"
                  >
                    Submit Answer
                  </Button>
                </>
              ) : (
                <Button
                  variant="primary"
                  size="md"
                  type="button"
                  disabled={isAdvancing}
                  onClick={handleNextOrFinish}
                  rightIcon={<ArrowRight className="w-4 h-4" />}
                  className="shadow-teal-glow font-bold text-sm sm:text-base py-2.5 px-6"
                >
                  {lastFeedback.isSessionComplete ? 'View Results & Report' : 'Next Question'}
                </Button>
              )}
            </div>
          </div>
        </Card>
      </div>
    </StepLayout>
  );
};
