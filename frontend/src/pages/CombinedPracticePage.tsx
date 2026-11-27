import React from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Layers, ArrowRight, CheckCircle2 } from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { StepLayout } from '../components/layout/StepLayout';
import { authService } from '../services/auth-service';

export const CombinedPracticePage: React.FC = () => {
  const { sessionId } = useParams<{ sessionId: string }>();
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const handleStartMcqStage = () => {
    navigate(`/session/${sessionId}/mcq`);
  };

  return (
    <StepLayout
      currentStep={5}
      title="Combined Practice Simulation"
      subtitle="A comprehensive two-stage assessment combining written diagnostics with oral conversational interview practice."
      user={currentUser}
    >
      <div className="space-y-6 text-left">
        {/* Intro Banner */}
        <Card className="space-y-6 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm p-6 sm:p-8">
          <div className="space-y-2.5 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-5">
            <div className="flex items-center gap-3">
              <div className="w-11 h-11 rounded-xl bg-teal-subtle dark:bg-teal/20 text-teal flex items-center justify-center">
                <Layers className="w-6 h-6" />
              </div>
              <h3 className="text-xl sm:text-2xl font-bold text-navy dark:text-white">Dual-Stage Practice Architecture</h3>
            </div>
            <p className="text-sm sm:text-base text-mutedSlate dark:text-slate-300 leading-relaxed max-w-2xl">
              In real technical loops, companies evaluate both your theoretical precision through online assessments and your verbal reasoning in team rounds. Combined Mode bridges both stages.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {/* Stage A */}
            <div className="p-6 rounded-card border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/50 dark:bg-surface-darkSubtle/40 space-y-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-md bg-navy dark:bg-[#121212] text-white text-sm font-bold flex items-center justify-center">
                    A
                  </div>
                  <h4 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Stage 1: MCQ Diagnostic</h4>
                </div>
                <Badge variant="teal" size="sm">Timed Bank</Badge>
              </div>
              <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-300 leading-relaxed">
                Objective multiple-choice questions covering technical fundamentals, core concepts, and domain-specific knowledge relevant to your role.
              </p>
              <ul className="text-sm sm:text-[15px] text-charcoal dark:text-slate-200 space-y-2 font-medium">
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-teal shrink-0" />
                  <span>Server-authoritative scoring</span>
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-teal shrink-0" />
                  <span>Pins technical knowledge gaps</span>
                </li>
              </ul>
            </div>

            {/* Stage B */}
            <div className="p-6 rounded-card border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/50 dark:bg-surface-darkSubtle/40 space-y-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div className="w-8 h-8 rounded-md bg-navy dark:bg-[#121212] text-teal text-sm font-bold flex items-center justify-center">
                    B
                  </div>
                  <h4 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Stage 2: Adaptive Voice Interview</h4>
                </div>
                <Badge variant="navy" size="sm">Conversational</Badge>
              </div>
              <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-300 leading-relaxed">
                Oral questions targeting the candidate's actual projects, architecture trade-offs, and adaptive follow-ups addressing missed concepts.
              </p>
              <ul className="text-sm sm:text-[15px] text-charcoal dark:text-slate-200 space-y-2 font-medium">
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-teal shrink-0" />
                  <span>Speech-to-text with typed fallback</span>
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-teal shrink-0" />
                  <span>Rubric-based depth & clarity scoring</span>
                </li>
              </ul>
            </div>
          </div>

          {/* Action to proceed */}
          <div className="pt-4 border-t border-coolGray-border dark:border-coolGray-darkBorder flex flex-col sm:flex-row items-center justify-between gap-4">
            <span className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400">
              You will begin with Stage 1 (MCQ), then seamlessly transition to Stage 2 (Voice).
            </span>

            <Button
              variant="primary"
              size="lg"
              onClick={handleStartMcqStage}
              rightIcon={<ArrowRight className="w-4 h-4" />}
              className="shadow-teal-glow font-bold w-full sm:w-auto text-sm sm:text-base py-3 px-8"
            >
              Begin Stage 1 (MCQ Diagnostic)
            </Button>
          </div>
        </Card>
      </div>
    </StepLayout>
  );
};
