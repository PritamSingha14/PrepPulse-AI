import {
  PracticeMode,
  InterviewType,
  DifficultyLevel,
  SessionStatus,
  SessionStage,
  QuestionType,
  EvaluationStatus,
  PriorityLevel,
  ConfidenceLevel,
  PlanItemStatus
} from './enums';

export * from './enums';

// Authentication
export interface UserDto {
  id: string;
  fullName: string;
  email: string;
  isGuest: boolean;
}

export interface AuthResponseDto {
  token: string;
  userId: string;
  fullName: string;
  email: string;
  isGuest: boolean;
}

export interface LoginRequestDto {
  email: string;
  password?: string;
  username?: string;
  isGuest?: boolean;
}

export interface RegisterRequestDto {
  fullName: string;
  email: string;
  password?: string;
}

// Candidate Profile & Resume
export interface CandidateSkillDto {
  name: string;
  category: string;
  proficiency?: 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
  isUserAdded: boolean;
}

export interface ProjectItemDto {
  title: string;
  description: string;
  technologies: string[];
  role?: string;
  highlights?: string[];
}

export interface ExperienceItemDto {
  company: string;
  role: string;
  startDate: string;
  endDate?: string;
  isCurrent: boolean;
  responsibilities: string[];
}

export interface EducationItemDto {
  institution: string;
  degree: string;
  fieldOfStudy: string;
  graduationYear?: number;
}

export interface CandidateProfileDto {
  id: string;
  userId: string | null;
  fullName: string;
  targetRole: string | null;
  education: EducationItemDto[];
  skills: CandidateSkillDto[];
  experience: ExperienceItemDto[];
  projects: ProjectItemDto[];
  certifications: string[];
  resumeDocumentId: string | null;
  updatedAt: string;
}

export interface ResumeUploadResponseDto {
  resumeDocumentId: string;
  originalFileName: string;
  contentType: string;
  fileSizeBytes: number;
  fileSha256?: string;
  extractedProfile: CandidateProfileDto;
  stageTimingsMs?: Record<string, number>;
  totalDurationMs?: number;
}

// Job Description & Match
export interface JobDescriptionDto {
  id: string;
  candidateProfileId: string;
  title: string;
  companyName: string | null;
  descriptionText: string;
  requiredSkills: string[];
  createdAt: string;
}

export interface JobMatchResultDto {
  jobDescriptionId: string;
  matchingSkills: string[];
  partialSkills: string[];
  missingSkills: string[];
  matchPercentage: number;
  suggestedFocusTopics: string[];
}

// Interview Session
export interface CreateSessionRequestDto {
  candidateProfileId: string;
  jobDescriptionId: string | null;
  targetRole: string;
  practiceMode: PracticeMode;
  interviewType: InterviewType;
  difficulty: DifficultyLevel;
  questionLimit: number;
}

export interface SessionResponseDto {
  id: string;
  candidateProfileId: string;
  jobDescriptionId: string | null;
  targetRole: string;
  practiceMode: PracticeMode;
  interviewType: InterviewType;
  difficulty: DifficultyLevel;
  questionLimit: number;
  status: SessionStatus;
  currentStage: SessionStage;
  currentQuestionNumber: number;
  startedAt: string | null;
  completedAt: string | null;
  overallScore: number | null;
  mcqScore: number | null;
  voiceScore: number | null;
  createdAt: string;
}

export interface QuestionOptionDto {
  id: string; // 'A' | 'B' | 'C' | 'D'
  text: string;
}

export interface PublicQuestionDto {
  id: string;
  sessionId: string;
  sequenceNumber: number;
  totalQuestions: number;
  questionType: QuestionType;
  category: string;
  skillKey: string;
  difficulty: DifficultyLevel;
  questionText: string;
  options: QuestionOptionDto[] | null;
}

export interface SubmitAnswerRequestDto {
  questionId: string;
  selectedOptionId?: string | null;
  answerText?: string | null;
  transcriptText?: string | null;
  answerDurationSeconds: number;
}

export interface AnswerFeedbackDto {
  overallScore: number;
  correctnessScore: number | null;
  completenessScore: number | null;
  reasoningScore: number | null;
  clarityScore: number | null;
  strengths: string[];
  missingConcepts: string[];
  incorrectConcepts: string[];
  explanation: string;
  improvedAnswer: string | null;
  correctOptionId: string | null;
}

export interface AnswerEvaluationResponseDto {
  answerId: string;
  sessionId: string;
  questionId: string;
  evaluationStatus: EvaluationStatus;
  score: number | null;
  feedback: AnswerFeedbackDto | null;
  isSessionComplete: boolean;
  nextQuestionAvailable: boolean;
}

export interface SkipQuestionRequestDto {
  questionId: string;
  durationSeconds?: number;
}

export interface SkipQuestionResponseDto {
  sessionId: string;
  questionId: string;
  isSessionComplete: boolean;
  nextQuestionAvailable: boolean;
  currentQuestionNumber: number;
  totalQuestions: number;
  status: string;
}

// Results & Analytics
export interface SkillAssessmentDto {
  skillKey: string;
  skillName: string;
  score: number;
  maxScore: number;
  evidenceCount: number;
  confidenceLevel: ConfidenceLevel;
}

export interface ImprovementPlanItemDto {
  id: string;
  topic: string;
  reason: string;
  priority: PriorityLevel;
  suggestedActivity: string;
  resourceUrl: string | null;
  status: PlanItemStatus;
}

export interface QuestionReviewItemDto {
  questionId: string;
  sequenceNumber: number;
  questionType: QuestionType;
  category: string;
  questionText: string;
  candidateAnswer: string | null;
  correctOptionId: string | null;
  score: number;
  feedbackExplanation: string;
  sampleAnswer: string | null;
}

export interface SessionResultDto {
  sessionId: string;
  targetRole: string;
  practiceMode: PracticeMode;
  difficulty: DifficultyLevel;
  status: SessionStatus;
  overallScore: number;
  mcqScore: number | null;
  voiceScore: number | null;
  totalQuestions: number;
  answeredQuestions: number;
  skippedQuestions?: number;
  evaluatedQuestions?: number;
  correctAnswers: number;
  incorrectAnswers: number;
  unansweredQuestions: number;
  skillAssessments: SkillAssessmentDto[];
  topStrengths: string[];
  keyWeaknesses: string[];
  improvementPlan: ImprovementPlanItemDto[];
  questionsReview: QuestionReviewItemDto[];
  completedAt: string;
}

export interface SessionHistoryItemDto {
  sessionId: string;
  targetRole: string;
  practiceMode: PracticeMode;
  interviewType: InterviewType;
  difficulty: DifficultyLevel;
  questionCount: number;
  overallScore: number;
  completedAt: string;
  status: SessionStatus;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
  path: string;
}
