import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  CheckCircle2,
  AlertCircle,
  TrendingUp,
  Download,
  RotateCcw,
  ExternalLink,
  BookOpen,
  ChevronDown,
  ChevronUp,
  FileText
} from 'lucide-react';
import confetti from 'canvas-confetti';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { ProgressBar } from '../components/common/ProgressBar';
import { StepLayout } from '../components/layout/StepLayout';
import { SessionResultDto } from '../types';
import { interviewService } from '../services/interview-service';
import { authService } from '../services/auth-service';
import { API_BASE_URL } from '../services/api-client';

export const ResultsDashboardPage: React.FC = () => {
  const { sessionId } = useParams<{ sessionId: string }>();
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const [results, setResults] = useState<SessionResultDto | null>(null);
  const [expandedQuestion, setExpandedQuestion] = useState<string | null>(null);
  const [isExportingPdf, setIsExportingPdf] = useState(false);

  useEffect(() => {
    if (!sessionId) return;
    interviewService.getResults(sessionId).then((data) => {
      setResults(data);
      // Trigger subtle celebration confetti for scores >= 75
      if (data.overallScore >= 75) {
        try {
          confetti({
            particleCount: 60,
            spread: 60,
            origin: { y: 0.6 },
          });
        } catch {}
      }
    });
  }, [sessionId]);

  const handleDownloadPdf = async () => {
    if (!results || !results.sessionId) return;

    setIsExportingPdf(true);
    try {
      // 1. Primary: Fetch binary PDF via interviewService and trigger download
      const blob = await interviewService.downloadPdfReport(results.sessionId);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `PrepPulse_Interview_Report_${results.sessionId}.pdf`;
      document.body.appendChild(a);
      a.click();
      // Keep URL active for 5 seconds so browser finishes file download
      setTimeout(() => {
        window.URL.revokeObjectURL(url);
        if (document.body.contains(a)) {
          document.body.removeChild(a);
        }
      }, 5000);
    } catch (err) {
      console.warn('Blob download encountered issue, falling back to direct server link:', err);
      // 2. Direct browser navigation fallback
      const directUrl = `${API_BASE_URL}/api/interview-sessions/${results.sessionId}/report/pdf`;
      const fallbackLink = document.createElement('a');
      fallbackLink.href = directUrl;
      fallbackLink.download = `PrepPulse_Interview_Report_${results.sessionId}.pdf`;
      fallbackLink.target = '_blank';
      document.body.appendChild(fallbackLink);
      fallbackLink.click();
      setTimeout(() => {
        if (document.body.contains(fallbackLink)) {
          document.body.removeChild(fallbackLink);
        }
      }, 2000);
    } finally {
      setTimeout(() => setIsExportingPdf(false), 800);
    }
  };

  if (!results) {
    return (
      <StepLayout
        currentStep={6}
        title="Session Performance Analytics"
        subtitle="Aggregating assessment scores and generating improvement plan..."
        user={currentUser}
      >
        <div className="py-20 text-center text-sm text-mutedSlate dark:text-slate-400">
          Evaluating session answers and calculating authoritative rubric metrics...
        </div>
      </StepLayout>
    );
  }

  return (
    <StepLayout
      currentStep={6}
      title="Interview Results & Action Plan"
      subtitle="Comprehensive performance breakdown with evidence-grounded feedback and prioritized study roadmap."
      user={currentUser}
    >
      <div id="report-container" className="space-y-6 text-left">
        {/* Top Summary Card */}
        <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-md space-y-6 p-6 sm:p-8">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-6">
            <div>
              <div className="flex items-center gap-2">
                <Badge variant="teal" size="sm">{results.practiceMode} PRACTICE</Badge>
                <Badge variant="navy" size="sm">{results.difficulty}</Badge>
              </div>
              <h2 className="text-2xl sm:text-3xl font-extrabold text-navy dark:text-white mt-2">{results.targetRole}</h2>
              <p className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 mt-1">
                Completed on {new Date(results.completedAt).toLocaleDateString()} • Session #{results.sessionId.substring(0, 8)}
              </p>
            </div>

            <div className="flex items-center gap-3 flex-wrap">
              <Button
                variant="outline"
                size="md"
                onClick={handleDownloadPdf}
                isLoading={isExportingPdf}
                leftIcon={<Download className="w-4 h-4 text-teal" />}
                className="text-sm sm:text-[15px] font-semibold py-2.5 px-4"
              >
                Download PDF Report
              </Button>
              <Button
                variant="primary"
                size="md"
                onClick={() => navigate('/session-config')}
                leftIcon={<RotateCcw className="w-4 h-4" />}
                className="text-sm sm:text-[15px] font-semibold shadow-teal-glow py-2.5 px-4"
              >
                Practice Again
              </Button>
            </div>
          </div>

          {/* Metric Badges / Scores */}
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {/* Overall Score */}
            <div className="p-4 sm:p-5 rounded-card bg-surface-subtle/80 dark:bg-surface-darkSubtle/60 border border-coolGray-border dark:border-coolGray-darkBorder space-y-1.5">
              <span className="text-xs sm:text-[13px] font-bold uppercase tracking-wider text-mutedSlate dark:text-slate-400">Overall Score</span>
              <div className="flex items-baseline gap-1">
                <span className="text-3xl sm:text-4xl font-extrabold text-navy dark:text-teal">{results.overallScore.toFixed(1)}</span>
                <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-medium">/100</span>
              </div>
              <p className="text-xs sm:text-[13px] text-teal-hover dark:text-teal font-medium">Weighted Rubric Evaluation</p>
            </div>

            {/* MCQ Score */}
            <div className="p-4 sm:p-5 rounded-card bg-surface-subtle/80 dark:bg-surface-darkSubtle/60 border border-coolGray-border dark:border-coolGray-darkBorder space-y-1.5">
              <span className="text-xs sm:text-[13px] font-bold uppercase tracking-wider text-mutedSlate dark:text-slate-400">MCQ Diagnostic</span>
              <div className="flex items-baseline gap-1">
                <span className="text-3xl sm:text-4xl font-extrabold text-navy dark:text-white">
                  {results.mcqScore !== null ? `${results.mcqScore.toFixed(1)}%` : 'N/A'}
                </span>
              </div>
              <p className="text-xs sm:text-[13px] text-mutedSlate dark:text-slate-400 font-medium">
                {results.correctAnswers} correct, {results.incorrectAnswers} incorrect
              </p>
            </div>

            {/* Voice Score */}
            <div className="p-4 sm:p-5 rounded-card bg-surface-subtle/80 dark:bg-surface-darkSubtle/60 border border-coolGray-border dark:border-coolGray-darkBorder space-y-1.5">
              <span className="text-xs sm:text-[13px] font-bold uppercase tracking-wider text-mutedSlate dark:text-slate-400">Oral Interview</span>
              <div className="flex items-baseline gap-1">
                <span className="text-3xl sm:text-4xl font-extrabold text-navy dark:text-white">
                  {results.voiceScore !== null ? `${results.voiceScore.toFixed(1)}%` : 'N/A'}
                </span>
              </div>
              <p className="text-xs sm:text-[13px] text-mutedSlate dark:text-slate-400 font-medium">Reasoning & Project Depth</p>
            </div>

            {/* Questions Answered */}
            <div className="p-4 sm:p-5 rounded-card bg-surface-subtle/80 dark:bg-surface-darkSubtle/60 border border-coolGray-border dark:border-coolGray-darkBorder space-y-1.5">
              <span className="text-xs sm:text-[13px] font-bold uppercase tracking-wider text-mutedSlate dark:text-slate-400">Completion</span>
              <div className="flex items-baseline gap-1">
                <span className="text-3xl sm:text-4xl font-extrabold text-navy dark:text-white">
                  {results.answeredQuestions}/{results.totalQuestions}
                </span>
                <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-medium">answered</span>
              </div>
              <p className="text-xs sm:text-[13px] text-mutedSlate dark:text-slate-400 font-medium">
                {results.skippedQuestions && results.skippedQuestions > 0 ? `${results.skippedQuestions} skipped • ` : ''}
                {results.unansweredQuestions && results.unansweredQuestions > 0 ? `${results.unansweredQuestions} unanswered` : '0 unanswered'}
              </p>
            </div>
          </div>
        </Card>

        {/* Skill-Wise Performance Breakdown */}
        <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm space-y-5 p-6 sm:p-7">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-4">
            <div className="flex items-center gap-2.5">
              <TrendingUp className="w-5 h-5 text-teal" />
              <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Skill-Wise Competency Analysis</h3>
            </div>
            <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-medium">Evaluated against target role benchmarks</span>
          </div>

          <div className="space-y-4">
            {results.skillAssessments.map((skill) => (
              <div key={skill.skillKey} className="space-y-2">
                <div className="flex items-center justify-between text-sm sm:text-base font-semibold">
                  <div className="flex items-center gap-2.5">
                    <span className="text-navy dark:text-white font-bold">{skill.skillName}</span>
                    <Badge variant="slate" size="sm">Confidence: {skill.confidenceLevel}</Badge>
                  </div>
                  <span className="text-charcoal dark:text-slate-200 font-bold">{skill.score.toFixed(1)}%</span>
                </div>
                <ProgressBar
                  value={skill.score}
                  color={skill.score >= 85 ? 'teal' : skill.score >= 75 ? 'navy' : 'warning'}
                  size="md"
                  showPercent={false}
                />
              </div>
            ))}
          </div>
        </Card>

        {/* Strengths and Weaknesses */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {/* Strengths */}
          <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm space-y-3.5 p-6 sm:p-7">
            <div className="flex items-center gap-2 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3 text-status-success font-bold text-base sm:text-lg">
              <CheckCircle2 className="w-5 h-5" />
              <span>Key Technical Strengths</span>
            </div>
            <ul className="space-y-3 text-sm sm:text-[15px] text-charcoal dark:text-slate-200">
              {results.topStrengths.map((str, idx) => (
                <li key={idx} className="flex items-start gap-2.5">
                  <div className="w-2 h-2 rounded-full bg-status-success mt-2 shrink-0" />
                  <span className="leading-relaxed">{str}</span>
                </li>
              ))}
            </ul>
          </Card>

          {/* Weaknesses */}
          <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm space-y-3.5 p-6 sm:p-7">
            <div className="flex items-center gap-2 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3 text-status-warning font-bold text-base sm:text-lg">
              <AlertCircle className="w-5 h-5" />
              <span>Priority Growth Areas</span>
            </div>
            <ul className="space-y-3 text-sm sm:text-[15px] text-charcoal dark:text-slate-200">
              {results.keyWeaknesses.map((weak, idx) => (
                <li key={idx} className="flex items-start gap-2.5">
                  <div className="w-2 h-2 rounded-full bg-status-warning mt-2 shrink-0" />
                  <span className="leading-relaxed">{weak}</span>
                </li>
              ))}
            </ul>
          </Card>
        </div>

        {/* Personalized Improvement Plan */}
        <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm space-y-4 p-6 sm:p-7">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-4">
            <div className="flex items-center gap-2.5">
              <BookOpen className="w-5 h-5 text-teal" />
              <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Prioritized Action & Improvement Roadmap</h3>
            </div>
            <Badge variant="teal" size="sm">Actionable Plan</Badge>
          </div>

          <div className="space-y-4">
            {results.improvementPlan.map((planItem) => (
              <div
                key={planItem.id}
                className="p-5 sm:p-6 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/40 dark:bg-surface-darkSubtle/40 space-y-3"
              >
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                  <div className="flex items-center gap-2.5">
                    <Badge
                      variant={
                        planItem.priority === 'HIGH'
                          ? 'error'
                          : planItem.priority === 'MEDIUM'
                          ? 'warning'
                          : 'slate'
                      }
                      size="sm"
                    >
                      {planItem.priority} PRIORITY
                    </Badge>
                    <h4 className="text-base sm:text-lg font-bold text-navy dark:text-white">{planItem.topic}</h4>
                  </div>
                  {planItem.resourceUrl && (
                    <a
                      href={planItem.resourceUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 text-xs sm:text-sm font-semibold text-teal hover:text-teal-hover dark:text-teal"
                    >
                      <span>Official Documentation</span>
                      <ExternalLink className="w-4 h-4" />
                    </a>
                  )}
                </div>

                <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-300 leading-relaxed">
                  <strong className="text-charcoal dark:text-white font-semibold">Diagnosis: </strong>
                  {planItem.reason}
                </p>

                <p className="text-sm sm:text-[15px] text-charcoal dark:text-slate-200 leading-relaxed bg-white dark:bg-surface-darkCard p-3.5 rounded border border-coolGray-border dark:border-coolGray-darkBorder">
                  <strong className="text-teal font-semibold">Suggested Activity: </strong>
                  {planItem.suggestedActivity}
                </p>
              </div>
            ))}
          </div>
        </Card>

        {/* Questions Review Palette */}
        <Card className="border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm space-y-4 p-6 sm:p-7">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-4">
            <div className="flex items-center gap-2.5">
              <FileText className="w-5 h-5 text-teal" />
              <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Detailed Question Review & Exemplary Answers</h3>
            </div>
            <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-semibold">
              {results.questionsReview.length} Questions Evaluated
            </span>
          </div>

          <div className="space-y-3.5">
            {results.questionsReview.map((qr) => {
              const isExpanded = expandedQuestion === qr.questionId;
              return (
                <div
                  key={qr.questionId}
                  className="rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder overflow-hidden bg-white dark:bg-surface-darkCard"
                >
                  <div
                    role="button"
                    tabIndex={0}
                    aria-expanded={isExpanded}
                    onKeyDown={(e) => {
                      if (e.key === ' ' || e.key === 'Enter') {
                        e.preventDefault();
                        setExpandedQuestion(isExpanded ? null : qr.questionId);
                      }
                    }}
                    onClick={() => setExpandedQuestion(isExpanded ? null : qr.questionId)}
                    className="p-4 sm:p-5 flex items-center justify-between gap-4 cursor-pointer hover:bg-surface-subtle dark:hover:bg-surface-darkSubtle/60 transition-colors focus-visible:ring-2 focus-visible:ring-teal focus-visible:outline-none"
                  >
                    <div className="flex items-center gap-3">
                      <span className="text-sm sm:text-base font-bold text-navy dark:text-teal w-7">#{qr.sequenceNumber}</span>
                      <Badge variant={qr.questionType === 'MCQ' ? 'slate' : 'teal'} size="sm">
                        {qr.questionType}
                      </Badge>
                      <span className="text-sm sm:text-base font-semibold text-charcoal dark:text-white truncate max-w-sm sm:max-w-md">
                        {qr.questionText}
                      </span>
                    </div>

                    <div className="flex items-center gap-3 shrink-0">
                      <span className="text-sm sm:text-base font-bold text-navy dark:text-white">{qr.score}/100</span>
                      {isExpanded ? (
                        <ChevronUp className="w-4 h-4 text-mutedSlate dark:text-slate-400" />
                      ) : (
                        <ChevronDown className="w-4 h-4 text-mutedSlate dark:text-slate-400" />
                      )}
                    </div>
                  </div>

                  {isExpanded && (
                    <div className="p-5 sm:p-6 border-t border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/30 dark:bg-surface-darkSubtle/30 space-y-4 text-sm sm:text-[15px]">
                      <div>
                        <span className="font-bold text-charcoal dark:text-white block mb-1">Your Response:</span>
                        <p className="text-mutedSlate dark:text-slate-300 italic bg-white dark:bg-surface-darkCard p-3.5 rounded border border-coolGray-border dark:border-coolGray-darkBorder leading-relaxed">
                          {qr.candidateAnswer || 'No response recorded.'}
                        </p>
                      </div>

                      <div>
                        <span className="font-bold text-navy dark:text-teal block mb-1">AI Rubric Evaluation:</span>
                        <p className="text-charcoal dark:text-slate-200 leading-relaxed">{qr.feedbackExplanation}</p>
                      </div>

                      {qr.sampleAnswer && (
                        <div className="p-4 sm:p-5 rounded bg-teal-subtle/60 dark:bg-teal/15 border border-teal/20 dark:border-teal/30 space-y-2">
                          <span className="font-bold text-teal-hover dark:text-teal block text-base">Senior Architect Sample Answer:</span>
                          <p className="font-mono text-xs sm:text-sm text-charcoal dark:text-slate-200 leading-relaxed bg-white dark:bg-surface-darkCard p-3.5 rounded border border-teal/10 dark:border-teal/20">
                            {qr.sampleAnswer}
                          </p>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </Card>
      </div>
    </StepLayout>
  );
};
