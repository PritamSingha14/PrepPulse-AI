import { apiClient, API_BASE_URL } from './api-client';
import {
  CreateSessionRequestDto,
  SessionResponseDto,
  PublicQuestionDto,
  SubmitAnswerRequestDto,
  AnswerEvaluationResponseDto,
  SkipQuestionResponseDto,
  SessionResultDto,
  SessionHistoryItemDto,
  QuestionReviewItemDto
} from '../types';
import {
  MOCK_QUESTIONS_POOL,
  MOCK_CORRECT_MCQ_ANSWERS,
  MOCK_EVALUATIONS,
  MOCK_COMPLETED_RESULT,
  MOCK_HISTORY
} from './mock-interview-data';

class InterviewService {
  private activeSession: SessionResponseDto | null = null;
  private currentQuestionIdx: number = 0;
  private sessionQuestions: PublicQuestionDto[] = [];
  private candidateAnswers: Record<string, SubmitAnswerRequestDto> = {};

  public async createSession(req: CreateSessionRequestDto): Promise<SessionResponseDto> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 600));
      const sessionId = 's-' + Math.random().toString(36).substring(2, 9);
      const stage = req.practiceMode === 'VOICE' ? 'VOICE' : 'MCQ';

      // Pick question pool according to mode
      let rawPool: PublicQuestionDto[] = [];
      if (req.practiceMode === 'MCQ') {
        rawPool = [...MOCK_QUESTIONS_POOL.MCQ];
      } else if (req.practiceMode === 'VOICE') {
        rawPool = [...MOCK_QUESTIONS_POOL.VOICE];
      } else {
        // COMBINED: MCQ questions first, then VOICE questions
        rawPool = [...MOCK_QUESTIONS_POOL.MCQ, ...MOCK_QUESTIONS_POOL.VOICE];
      }

      const limit = Math.min(rawPool.length, req.questionLimit || rawPool.length);
      const questions: PublicQuestionDto[] = rawPool.slice(0, limit).map((q, idx) => ({
        ...q,
        sequenceNumber: idx + 1,
        totalQuestions: limit,
      }));

      this.sessionQuestions = questions;
      this.currentQuestionIdx = 0;
      this.candidateAnswers = {};

      const session: SessionResponseDto = {
        id: sessionId,
        candidateProfileId: req.candidateProfileId,
        jobDescriptionId: req.jobDescriptionId,
        targetRole: req.targetRole,
        practiceMode: req.practiceMode,
        interviewType: req.interviewType,
        difficulty: req.difficulty,
        questionLimit: questions.length,
        status: 'IN_PROGRESS',
        currentStage: stage,
        currentQuestionNumber: 1,
        startedAt: new Date().toISOString(),
        completedAt: null,
        overallScore: null,
        mcqScore: null,
        voiceScore: null,
        createdAt: new Date().toISOString(),
      };
      this.activeSession = session;
      return session;
    }

    const session = await apiClient.request<SessionResponseDto>('/api/interview-sessions', {
      method: 'POST',
      body: JSON.stringify(req),
    });
    this.activeSession = session;
    return session;
  }

  public async getCurrentQuestion(sessionId: string): Promise<PublicQuestionDto | null> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 200));
      if (this.currentQuestionIdx >= this.sessionQuestions.length) {
        return null;
      }
      return this.sessionQuestions[this.currentQuestionIdx];
    }

    try {
      const q = await apiClient.request<PublicQuestionDto | null>(`/api/interview-sessions/${sessionId}/current-question`);
      return q;
    } catch (err: any) {
      if (err?.status === 404 || err?.status === 204) {
        return null;
      }
      throw err;
    }
  }

  public async submitAnswer(
    sessionId: string,
    req: SubmitAnswerRequestDto
  ): Promise<AnswerEvaluationResponseDto> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 600)); // Simulate AI evaluation latency
      this.candidateAnswers[req.questionId] = req;

      const currentQ = this.sessionQuestions[this.currentQuestionIdx];
      const isMcq = currentQ?.questionType === 'MCQ' || !!req.selectedOptionId;
      const isLast = this.currentQuestionIdx >= this.sessionQuestions.length - 1;

      let evalDto: AnswerEvaluationResponseDto;

      if (isMcq) {
        const correctOpt = MOCK_CORRECT_MCQ_ANSWERS[req.questionId] || 'B';
        const isCorrect = req.selectedOptionId === correctOpt;
        evalDto = {
          answerId: 'ans-' + Math.random().toString(36).substring(2, 7),
          sessionId,
          questionId: req.questionId,
          evaluationStatus: 'COMPLETED',
          score: isCorrect ? 100 : 0,
          isSessionComplete: isLast,
          nextQuestionAvailable: !isLast,
          feedback: {
            overallScore: isCorrect ? 100 : 0,
            correctnessScore: isCorrect ? 100 : 0,
            completenessScore: 100,
            reasoningScore: isCorrect ? 100 : 0,
            clarityScore: 100,
            correctOptionId: correctOpt,
            strengths: isCorrect ? ['Selected authoritative correct choice based on computer science fundamentals.'] : [],
            missingConcepts: !isCorrect ? ['Expected review of core concept options and time complexity trade-offs.'] : [],
            incorrectConcepts: !isCorrect ? ['Selected alternative option which fails the key criteria stated in question.'] : [],
            explanation: isCorrect
              ? `Correct. Option ${correctOpt} accurately satisfies the problem definition.`
              : `Incorrect. The correct option is ${correctOpt}. Review the conceptual requirements.`,
            improvedAnswer: `Option ${correctOpt} is the correct answer.`,
          },
        };
      } else {
        // Voice / Technical / Project evaluation
        const canned = MOCK_EVALUATIONS[req.questionId];
        evalDto = canned || {
          answerId: 'ans-' + Math.random().toString(36).substring(2, 7),
          sessionId,
          questionId: req.questionId,
          evaluationStatus: 'COMPLETED',
          score: 85,
          isSessionComplete: isLast,
          nextQuestionAvailable: !isLast,
          feedback: {
            overallScore: 85,
            correctnessScore: 88,
            completenessScore: 82,
            reasoningScore: 85,
            clarityScore: 85,
            correctOptionId: null,
            strengths: ['Addressed the main architectural concept with technical accuracy.'],
            missingConcepts: ['Could mention failure modes or observability metrics.'],
            incorrectConcepts: [],
            explanation: 'Solid conceptual answer demonstrating understanding of the topic.',
            improvedAnswer: 'A comprehensive answer covering the core principles, trade-offs, and production considerations.',
          },
        };
        evalDto.isSessionComplete = isLast;
        evalDto.nextQuestionAvailable = !isLast;
      }

      this.currentQuestionIdx++;
      if (this.activeSession) {
        this.activeSession.currentQuestionNumber = this.currentQuestionIdx + 1;
        if (isLast) {
          this.activeSession.status = 'COMPLETED';
          this.activeSession.currentStage = 'COMPLETED';
        }
      }

      return evalDto;
    }

    return await apiClient.request<AnswerEvaluationResponseDto>(`/api/interview-sessions/${sessionId}/answers`, {
      method: 'POST',
      body: JSON.stringify(req),
    });
  }

  public async skipQuestion(
    sessionId: string,
    questionId: string,
    durationSeconds: number = 0
  ): Promise<{ isSessionComplete: boolean; nextQuestionAvailable: boolean }> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 200));
      this.candidateAnswers[questionId] = {
        questionId,
        selectedOptionId: null,
        answerText: null,
        transcriptText: null,
        answerDurationSeconds: durationSeconds,
      };

      const isLast = this.currentQuestionIdx >= this.sessionQuestions.length - 1;
      this.currentQuestionIdx++;

      if (this.activeSession) {
        this.activeSession.currentQuestionNumber = this.currentQuestionIdx + 1;
        if (isLast) {
          this.activeSession.status = 'COMPLETED';
          this.activeSession.currentStage = 'COMPLETED';
        }
      }

      return {
        isSessionComplete: isLast,
        nextQuestionAvailable: !isLast,
      };
    }

    // Dedicated skip question endpoint: POST /api/interview-sessions/${sessionId}/skip
    const res = await apiClient.request<SkipQuestionResponseDto>(`/api/interview-sessions/${sessionId}/skip`, {
      method: 'POST',
      body: JSON.stringify({
        questionId,
        durationSeconds,
      }),
    });

    return {
      isSessionComplete: res.isSessionComplete,
      nextQuestionAvailable: res.nextQuestionAvailable,
    };
  }

  public async getResults(sessionId: string): Promise<SessionResultDto> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 400));

      const totalQ = this.sessionQuestions.length || MOCK_COMPLETED_RESULT.totalQuestions;
      let correctAnswersCount = 0;
      let incorrectAnswersCount = 0;
      let unansweredCount = 0;

      const questionsReview: QuestionReviewItemDto[] = (this.sessionQuestions.length > 0
        ? this.sessionQuestions
        : MOCK_QUESTIONS_POOL.MCQ
      ).map((q, idx) => {
        const ans = this.candidateAnswers[q.id];
        const correctOpt = MOCK_CORRECT_MCQ_ANSWERS[q.id] || 'B';
        const isMcq = q.questionType === 'MCQ' || (q.options && q.options.length > 0);

        if (!ans || (!ans.selectedOptionId && !ans.answerText && !ans.transcriptText)) {
          unansweredCount++;
          return {
            questionId: q.id,
            sequenceNumber: idx + 1,
            questionType: q.questionType,
            category: q.category,
            questionText: q.questionText,
            candidateAnswer: 'Question skipped by candidate',
            correctOptionId: isMcq ? correctOpt : null,
            score: 0,
            feedbackExplanation: 'This question was skipped. Review the sample answer and official documentation to prepare.',
            sampleAnswer: q.options?.find(o => o.id === correctOpt)?.text || 'Review the core architectural principles.',
          };
        }

        if (isMcq) {
          const isCorrect = ans.selectedOptionId === correctOpt;
          if (isCorrect) correctAnswersCount++;
          else incorrectAnswersCount++;

          const chosenOptText = q.options?.find(o => o.id === ans.selectedOptionId)?.text || ans.selectedOptionId;
          return {
            questionId: q.id,
            sequenceNumber: idx + 1,
            questionType: q.questionType,
            category: q.category,
            questionText: q.questionText,
            candidateAnswer: `Option ${ans.selectedOptionId}: ${chosenOptText}`,
            correctOptionId: correctOpt,
            score: isCorrect ? 100 : 0,
            feedbackExplanation: isCorrect
              ? `Correct! Option ${correctOpt} accurately answers the technical problem.`
              : `Incorrect. The correct option is ${correctOpt}.`,
            sampleAnswer: `Option ${correctOpt}: ${q.options?.find(o => o.id === correctOpt)?.text}`,
          };
        } else {
          correctAnswersCount++;
          return {
            questionId: q.id,
            sequenceNumber: idx + 1,
            questionType: q.questionType,
            category: q.category,
            questionText: q.questionText,
            candidateAnswer: ans.transcriptText || ans.answerText || 'Oral response recorded',
            correctOptionId: null,
            score: 85,
            feedbackExplanation: 'Demonstrated good architectural reasoning and technical depth.',
            sampleAnswer: 'Comprehensive answer covering core principles and production trade-offs.',
          };
        }
      });

      const answeredCount = totalQ - unansweredCount;
      const mcqScore = totalQ > 0 ? (correctAnswersCount / totalQ) * 100 : 0;
      const overallScore = Math.max(0, Math.min(100, Math.round(mcqScore * 10) / 10));

      return {
        ...MOCK_COMPLETED_RESULT,
        sessionId,
        overallScore,
        mcqScore,
        voiceScore: this.activeSession?.practiceMode === 'MCQ' ? null : 81.5,
        totalQuestions: totalQ,
        answeredQuestions: answeredCount,
        correctAnswers: correctAnswersCount,
        incorrectAnswers: incorrectAnswersCount,
        unansweredQuestions: unansweredCount,
        questionsReview,
        completedAt: new Date().toISOString(),
      };
    }

    return await apiClient.request<SessionResultDto>(`/api/interview-sessions/${sessionId}/results`);
  }

  public async getHistory(): Promise<SessionHistoryItemDto[]> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 300));
      return [...MOCK_HISTORY];
    }

    return await apiClient.request<SessionHistoryItemDto[]>('/api/interview-sessions/history');
  }

  public async downloadPdfReport(sessionId: string): Promise<Blob> {
    const token = apiClient.getToken();
    const headers: Record<string, string> = {
      'Accept': 'application/pdf',
    };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    const res = await fetch(`${API_BASE_URL}/api/interview-sessions/${sessionId}/report/pdf`, {
      method: 'GET',
      headers,
    });
    if (!res.ok) {
      throw new Error(`Failed to download PDF report: HTTP ${res.status}`);
    }
    return await res.blob();
  }

  public getActiveSession(): SessionResponseDto | null {
    return this.activeSession;
  }
}

export const interviewService = new InterviewService();
