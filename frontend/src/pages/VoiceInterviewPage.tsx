import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Mic,
  Square,
  Volume2,
  VolumeX,
  Keyboard,
  RotateCcw,
  Send,
  ArrowRight,
  Clock,
  CheckCircle2,
  AlertCircle,
  SkipForward,
  Sparkles,
  Loader2,
} from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { StepLayout } from '../components/layout/StepLayout';
import { AudioVisualizer } from '../components/audio/AudioVisualizer';
import { MicTestModal } from '../components/audio/MicTestModal';
import { PublicQuestionDto, AnswerEvaluationResponseDto } from '../types';
import { interviewService } from '../services/interview-service';
import { authService } from '../services/auth-service';
import { audioService } from '../services/audio-service';

type RecordingState = 'IDLE' | 'RECORDING' | 'READY' | 'ERROR';

export const VoiceInterviewPage: React.FC = () => {
  const { sessionId } = useParams<{ sessionId: string }>();
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const [question, setQuestion] = useState<PublicQuestionDto | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  // Simplified Recording State (IDLE -> RECORDING -> READY / ERROR)
  const [recordingState, setRecordingState] = useState<RecordingState>('IDLE');
  const [isMicTestOpen, setIsMicTestOpen] = useState(false);
  const [hasMicSupport, setHasMicSupport] = useState(true);
  const [micPermission, setMicPermission] = useState<'prompt' | 'granted' | 'denied'>('prompt');
  const [transcriptText, setTranscriptText] = useState('');
  const [typedAnswer, setTypedAnswer] = useState('');
  const [isTypingMode, setIsTypingMode] = useState(false);
  const [isSpeakingQuestion, setIsSpeakingQuestion] = useState(false);

  // Timers
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [recordingSeconds, setRecordingSeconds] = useState(0);

  // Evaluation & Action States
  const [isEvaluating, setIsEvaluating] = useState(false);
  const [isSkipping, setIsSkipping] = useState(false);
  const [isAiTranscribing, setIsAiTranscribing] = useState(false);
  const [evalError, setEvalError] = useState<string | null>(null);
  const [evalResult, setEvalResult] = useState<AnswerEvaluationResponseDto | null>(null);

  // Audio References
  const recognitionRef = useRef<any>(null);
  const mediaStreamRef = useRef<MediaStream | null>(null);
  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const audioChunksRef = useRef<Blob[]>([]);
  const recordedBlobRef = useRef<Blob | null>(null);
  const isRecordingActiveRef = useRef<boolean>(false);
  const committedSegmentsRef = useRef<string[]>([]);

  // Stop all active microphone tracks
  const stopMicrophoneTracks = useCallback(() => {
    if (mediaStreamRef.current) {
      mediaStreamRef.current.getTracks().forEach((track) => {
        try {
          track.stop();
        } catch {}
      });
      mediaStreamRef.current = null;
    }
  }, []);

  // Initialize Speech Recognition with real-time text stream and continuous restart
  useEffect(() => {
    const SpeechRecognition =
      (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;

    if (!SpeechRecognition) {
      setHasMicSupport(false);
      setIsTypingMode(true);
      return;
    }

    try {
      const recognition = new SpeechRecognition();
      recognition.continuous = true;
      recognition.interimResults = true;
      // Default to Indian English / browser language automatically without UI clutter
      recognition.lang = 'en-IN';
      recognition.maxAlternatives = 1;

      // Real-time sound-to-text: directly write spoken words into the main textarea as you speak
      recognition.onresult = (event: any) => {
        let sessionWords = '';

        for (let i = 0; i < event.results.length; i++) {
          sessionWords += event.results[i][0].transcript + ' ';
        }

        const committed = committedSegmentsRef.current.join(' ').trim();
        const fullTranscript = [committed, sessionWords.trim()].filter(Boolean).join(' ').trim();

        setTranscriptText(fullTranscript);
      };

      recognition.onerror = (event: any) => {
        console.warn('Speech recognition status:', event.error);
        if (event.error === 'no-speech' || event.error === 'network' || event.error === 'aborted') {
          return;
        }
        if (event.error === 'not-allowed' || event.error === 'service-not-allowed') {
          isRecordingActiveRef.current = false;
          setRecordingState('ERROR');
          setMicPermission('denied');
          setIsTypingMode(true);
          stopMicrophoneTracks();
        }
      };

      recognition.onend = () => {
        // Continuous restart while recording is active (thinking pauses won't drop session)
        if (isRecordingActiveRef.current) {
          setTranscriptText((current) => {
            if (current.trim()) {
              committedSegmentsRef.current = [current.trim()];
            }
            return current;
          });

          try {
            recognitionRef.current?.start();
          } catch {
            setTimeout(() => {
              if (isRecordingActiveRef.current) {
                try {
                  recognitionRef.current?.start();
                } catch {}
              }
            }, 60);
          }
        }
      };

      recognitionRef.current = recognition;
    } catch {
      setHasMicSupport(false);
      setIsTypingMode(true);
    }

    return () => {
      isRecordingActiveRef.current = false;
      if (recognitionRef.current) {
        try {
          recognitionRef.current.stop();
        } catch {}
      }
      stopMicrophoneTracks();
      if ('speechSynthesis' in window) {
        window.speechSynthesis.cancel();
      }
    };
  }, [stopMicrophoneTracks]);

  // Load current question from server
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
        setTranscriptText('');
        committedSegmentsRef.current = [];
        setTypedAnswer('');
        setEvalResult(null);
        setEvalError(null);
        setElapsedSeconds(0);
        setRecordingSeconds(0);
        isRecordingActiveRef.current = false;
        setRecordingState('IDLE');
      }
    } catch (err: any) {
      console.error('Failed to load current question:', err);
      setLoadError(err.message || 'Unable to retrieve current interview question.');
    } finally {
      setIsLoading(false);
    }
  }, [sessionId, navigate]);

  useEffect(() => {
    loadQuestion();
  }, [loadQuestion]);

  // Total session timer
  useEffect(() => {
    if (isLoading || evalResult) return;
    const timer = setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);
    return () => clearInterval(timer);
  }, [isLoading, evalResult]);

  // Continuous recording duration counter
  useEffect(() => {
    if (recordingState !== 'RECORDING') return;
    const recTimer = setInterval(() => {
      setRecordingSeconds((prev) => prev + 1);
    }, 1000);
    return () => clearInterval(recTimer);
  }, [recordingState]);

  const formatTimer = (totalSeconds: number) => {
    const mins = Math.floor(totalSeconds / 60);
    const secs = totalSeconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  const handleToggleSpeakQuestion = () => {
    if (!('speechSynthesis' in window) || !question) return;

    if (isSpeakingQuestion) {
      window.speechSynthesis.cancel();
      setIsSpeakingQuestion(false);
      return;
    }

    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(question.questionText);
    utterance.rate = 1.0;
    utterance.pitch = 1.0;

    const voices = window.speechSynthesis.getVoices();
    const naturalVoice =
      voices.find((v) => v.lang.includes('en') && (v.name.includes('Natural') || v.name.includes('Google'))) ||
      voices.find((v) => v.lang.includes('en'));
    if (naturalVoice) utterance.voice = naturalVoice;

    utterance.onend = () => setIsSpeakingQuestion(false);
    utterance.onerror = () => setIsSpeakingQuestion(false);

    setIsSpeakingQuestion(true);
    window.speechSynthesis.speak(utterance);
  };

  // Start recording voice speech with high sensitivity and dual-engine capture
  const handleStartRecording = async () => {
    if (recordingState === 'RECORDING' || isEvaluating || evalResult) return;

    try {
      if ('speechSynthesis' in window) {
        window.speechSynthesis.cancel();
        setIsSpeakingQuestion(false);
      }

      audioChunksRef.current = [];
      recordedBlobRef.current = null;

      // Relaxed audio constraints: disable noiseSuppression to prevent gating soft speech
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: {
          echoCancellation: true,
          noiseSuppression: false, // Ensures whispers and soft sounds are NOT filtered out
          autoGainControl: true,  // Automatically boosts quiet microphones
          channelCount: 1,
        },
      });

      mediaStreamRef.current = stream;
      setMicPermission('granted');
      isRecordingActiveRef.current = true;
      setRecordingState('RECORDING');
      setRecordingSeconds(0);

      // Start MediaRecorder alongside Web Speech for reliable fallback and AI transcription
      try {
        const mimeType = MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
          ? 'audio/webm;codecs=opus'
          : MediaRecorder.isTypeSupported('audio/webm')
          ? 'audio/webm'
          : '';
        const recorder = mimeType ? new MediaRecorder(stream, { mimeType }) : new MediaRecorder(stream);
        recorder.ondataavailable = (e) => {
          if (e.data && e.data.size > 0) {
            audioChunksRef.current.push(e.data);
          }
        };
        recorder.onstop = () => {
          if (audioChunksRef.current.length > 0) {
            const recordedBlob = new Blob(audioChunksRef.current, { type: recorder.mimeType || 'audio/webm' });
            recordedBlobRef.current = recordedBlob;
          }
        };
        mediaRecorderRef.current = recorder;
        recorder.start(200);
      } catch (recErr) {
        console.warn('MediaRecorder init notice:', recErr);
      }

      // Preserve previously existing text in textarea
      if (transcriptText.trim()) {
        committedSegmentsRef.current = [transcriptText.trim()];
      }

      if (recognitionRef.current) {
        try {
          recognitionRef.current.start();
        } catch (recErr) {
          console.warn('SpeechRecognition start notice:', recErr);
        }
      }
    } catch (err) {
      console.error('Microphone start failed:', err);
      isRecordingActiveRef.current = false;
      setRecordingState('ERROR');
      stopMicrophoneTracks();
    }
  };

  // Stop recording instantly and finalize audio buffers
  const handleStopRecording = () => {
    if (recordingState !== 'RECORDING' && !isRecordingActiveRef.current) return;

    isRecordingActiveRef.current = false;

    if (recognitionRef.current) {
      try {
        recognitionRef.current.stop();
      } catch {}
    }

    if (mediaRecorderRef.current && mediaRecorderRef.current.state !== 'inactive') {
      try {
        mediaRecorderRef.current.stop();
      } catch {}
    }

    stopMicrophoneTracks();
    setRecordingState('READY');

    // Automatic AI Transcription Fallback: If candidate spoke softly/whispered and SpeechRecognition was empty
    setTimeout(() => {
      setTranscriptText((currText) => {
        if (!currText.trim() && audioChunksRef.current.length > 0) {
          triggerAiTranscription();
        }
        return currText;
      });
    }, 400);
  };

  // Call backend Gemini AI audio transcription for high-accuracy capture of soft speech
  const triggerAiTranscription = async () => {
    let blob = recordedBlobRef.current;
    if (!blob && audioChunksRef.current.length > 0) {
      blob = new Blob(audioChunksRef.current, { type: 'audio/webm' });
      recordedBlobRef.current = blob;
    }
    if (!blob || isAiTranscribing) return;

    setIsAiTranscribing(true);
    try {
      const result = await audioService.transcribeAudio(blob, {
        questionContext: question?.questionText,
        candidateSkills: question?.skillKey,
      });

      if (result.success && result.transcript && result.transcript.trim()) {
        const cleanTranscript = result.transcript.trim();
        setTranscriptText((prev) => {
          const combined = [prev.trim(), cleanTranscript].filter(Boolean).join(' ').trim();
          committedSegmentsRef.current = [combined];
          return combined;
        });
      }
    } catch (err) {
      console.warn('AI transcription fallback notice:', err);
    } finally {
      setIsAiTranscribing(false);
    }
  };

  const handleResetAnswer = () => {
    handleStopRecording();
    setTranscriptText('');
    committedSegmentsRef.current = [];
    audioChunksRef.current = [];
    recordedBlobRef.current = null;
    setIsAiTranscribing(false);
    setTypedAnswer('');
    setRecordingSeconds(0);
    setEvalError(null);
    setRecordingState('IDLE');
  };

  const handleSkipQuestion = async () => {
    if (!sessionId || !question || isEvaluating || isSkipping) return;
    setIsSkipping(true);
    handleStopRecording();

    try {
      const nextQ = await interviewService.skipQuestion(sessionId, question.id);
      if (!nextQ) {
        navigate(`/session/${sessionId}/results`);
      } else {
        await loadQuestion();
      }
    } catch (err: any) {
      console.error('Failed to skip question:', err);
      setEvalError(err.message || 'Unable to skip question.');
    } finally {
      setIsSkipping(false);
    }
  };

  const handleSubmitAnswer = async () => {
    const finalAnswer = isTypingMode ? typedAnswer.trim() : transcriptText.trim();
    if (!sessionId || !question || !finalAnswer || isEvaluating) return;

    handleStopRecording();

    setIsEvaluating(true);
    setEvalError(null);

    try {
      const evaluation = await interviewService.submitAnswer(sessionId, {
        questionId: question.id,
        answerText: finalAnswer,
        transcriptText: finalAnswer,
        answerDurationSeconds: Math.max(1, recordingSeconds || elapsedSeconds),
      });

      setEvalResult(evaluation);
    } catch (err: any) {
      console.error('Error submitting answer:', err);
      setEvalError(err.message || 'Failed to evaluate your answer. Please retry.');
    } finally {
      setIsEvaluating(false);
    }
  };

  const handleNextQuestion = async () => {
    await loadQuestion();
  };

  if (isLoading) {
    return (
      <StepLayout
        currentStep={5}
        title="Voice Mock Interview"
        subtitle="Loading your question..."
        user={currentUser}
      >
        <div className="flex flex-col items-center justify-center min-h-[350px] space-y-4">
          <div className="w-12 h-12 border-4 border-teal border-t-transparent rounded-full animate-spin" />
          <p className="text-sm font-semibold text-mutedSlate dark:text-slate-400">
            Preparing your interview workspace...
          </p>
        </div>
      </StepLayout>
    );
  }

  if (loadError || !question) {
    return (
      <StepLayout
        currentStep={5}
        title="Voice Mock Interview"
        subtitle="Session Workspace"
        user={currentUser}
      >
        <Card className="max-w-xl mx-auto p-8 text-center space-y-4 border-coolGray-border dark:border-coolGray-darkBorder">
          <AlertCircle className="w-12 h-12 text-status-warning mx-auto" />
          <h2 className="text-lg font-bold text-navy dark:text-white">Question Unavailable</h2>
          <p className="text-sm text-mutedSlate dark:text-slate-300">
            {loadError || 'All questions for this session have been completed.'}
          </p>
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

  const currentAnswerText = isTypingMode ? typedAnswer : transcriptText;

  // Submit button active as soon as valid text exists and evaluation is not pending
  const isSubmitDisabled =
    recordingState === 'RECORDING' ||
    isEvaluating ||
    isSkipping ||
    !currentAnswerText.trim() ||
    !!evalResult;

  return (
    <StepLayout
      currentStep={5}
      title="Voice Mock Interview Workspace"
      subtitle="Speak your response naturally into your microphone or switch to Typed Fallback."
      user={currentUser}
    >
      <div className="space-y-6 text-left">
        {/* Status Bar */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 p-4 rounded-card bg-white dark:bg-surface-darkCard border border-coolGray-border dark:border-coolGray-darkBorder shadow-soft-sm">
          <div className="flex items-center gap-3.5">
            <div className="w-10 h-10 rounded-lg bg-teal-light dark:bg-teal/20 text-teal flex items-center justify-center font-bold text-base">
              <Mic className="w-5 h-5 text-teal" />
            </div>
            <div>
              <span className="text-xs sm:text-[13px] font-bold uppercase text-mutedSlate dark:text-slate-400 tracking-wider">
                Question {question.sequenceNumber} of {question.totalQuestions}
              </span>
              <div className="flex items-center gap-2 mt-0.5">
                <span className="text-sm sm:text-base font-bold text-charcoal dark:text-white">
                  {question.category || 'Technical Discussion'}
                </span>
                <Badge variant="slate" size="sm" className="font-semibold text-[11px] py-0 px-2 uppercase">
                  {question.questionType}
                </Badge>
              </div>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <button
              onClick={() => setIsMicTestOpen(true)}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-btn text-xs font-semibold text-teal hover:bg-teal-subtle/50 dark:hover:bg-teal/10 border border-teal/30 transition-colors"
            >
              <Mic className="w-3.5 h-3.5" />
              <span>Test Mic</span>
            </button>
            <div className="flex items-center gap-2 text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-mono bg-surface-subtle dark:bg-surface-darkSubtle px-3 py-1.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder font-bold">
              <Clock className="w-4 h-4 text-teal" />
              <span>{formatTimer(elapsedSeconds)}</span>
            </div>
            <button
              onClick={handleToggleSpeakQuestion}
              className={`p-2 rounded-btn border transition-colors cursor-pointer ${
                isSpeakingQuestion
                  ? 'bg-teal text-white border-teal shadow-teal-glow animate-pulse'
                  : 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-400 border-coolGray-border dark:border-coolGray-darkBorder hover:text-charcoal dark:hover:text-white'
              }`}
              title={isSpeakingQuestion ? 'Stop speaking' : 'Read question aloud'}
            >
              {isSpeakingQuestion ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
            </button>
          </div>
        </div>

        {/* Interviewer Question Card */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs sm:text-sm font-bold uppercase tracking-wider text-teal">
              Interviewer Question
            </span>
            <Badge variant="slate" size="sm" className="font-semibold text-xs py-0.5 px-2.5">
              {question.difficulty}
            </Badge>
          </div>

          <h2 className="text-base sm:text-xl font-bold text-navy dark:text-white leading-relaxed">
            "{question.questionText}"
          </h2>

          {/* Mode Switcher */}
          <div className="flex items-center justify-between pt-3 border-t border-coolGray-border dark:border-coolGray-darkBorder text-sm">
            <span className="text-mutedSlate dark:text-slate-400 font-semibold">Input mode:</span>
            <div className="flex items-center gap-2">
              <button
                onClick={() => setIsTypingMode(false)}
                disabled={!hasMicSupport || micPermission === 'denied'}
                className={`flex items-center gap-1.5 px-3.5 py-1.5 rounded-btn text-xs sm:text-sm font-semibold transition-colors cursor-pointer ${
                  !isTypingMode
                    ? 'bg-teal text-white shadow-teal-glow'
                    : 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-400 hover:text-white'
                }`}
              >
                <Mic className="w-3.5 h-3.5" />
                <span>Voice Speech</span>
              </button>
              <button
                onClick={() => {
                  handleStopRecording();
                  setIsTypingMode(true);
                }}
                className={`flex items-center gap-1.5 px-3.5 py-1.5 rounded-btn text-xs sm:text-sm font-semibold transition-colors cursor-pointer ${
                  isTypingMode
                    ? 'bg-navy dark:bg-[#121212] text-white border border-teal'
                    : 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate dark:text-slate-400 hover:text-white'
                }`}
              >
                <Keyboard className="w-3.5 h-3.5" />
                <span>Typed Fallback</span>
              </button>
            </div>
          </div>
        </Card>

        {/* Answer Workspace */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          {!isTypingMode ? (
            /* Voice Area */
            <div className="space-y-4">
              <div className="flex items-center justify-between flex-wrap gap-2">
                <span className="text-sm font-bold text-charcoal dark:text-white">
                  Speech Transcription (Editable):
                </span>

                {recordingState === 'RECORDING' && (
                  <div className="flex items-center gap-2 text-xs font-semibold text-status-error bg-status-error-bg/30 px-3 py-1 rounded-full border border-status-error/30 animate-pulse">
                    <span className="w-2 h-2 rounded-full bg-status-error animate-ping" />
                    <span>Recording ({formatTimer(recordingSeconds)})</span>
                  </div>
                )}

                {isAiTranscribing && (
                  <div className="flex items-center gap-2 text-xs font-semibold text-teal bg-teal-light/30 dark:bg-teal/20 px-3 py-1 rounded-full border border-teal/40 animate-pulse">
                    <Loader2 className="w-3 h-3 animate-spin" />
                    <span>Gemini AI capturing soft audio & whispers accurately...</span>
                  </div>
                )}
              </div>

              {/* Minimal Clean Audio Sound Monitor (visible only while recording) */}
              <AudioVisualizer
                stream={mediaStreamRef.current}
                isRecording={recordingState === 'RECORDING'}
              />

              {/* Direct Live Textarea */}
              <textarea
                value={transcriptText}
                onChange={(e) => {
                  setTranscriptText(e.target.value);
                  committedSegmentsRef.current = [e.target.value.trim()];
                }}
                disabled={!!evalResult || isEvaluating}
                placeholder={
                  recordingState === 'RECORDING'
                    ? 'Listening... Speak your answer now. Spoken words convert directly into this box.'
                    : "Click 'Start Recording' below to speak your answer, or switch to Typed Fallback."
                }
                rows={6}
                className="w-full text-sm sm:text-base p-4 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/30 dark:bg-surface-darkSubtle/50 text-charcoal dark:text-white focus:outline-none focus:border-teal leading-relaxed disabled:opacity-75 font-normal"
              />

              {/* Clean Action Controls */}
              <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 pt-2">
                <div className="flex items-center gap-2 flex-wrap">
                  {recordingState !== 'RECORDING' ? (
                    <Button
                      variant="primary"
                      size="md"
                      onClick={handleStartRecording}
                      disabled={!!evalResult || isEvaluating || isSkipping || !hasMicSupport || micPermission === 'denied'}
                      leftIcon={<Mic className="w-4 h-4" />}
                      className="text-sm sm:text-base font-semibold shadow-teal-glow py-2.5 px-6"
                    >
                      Start Recording
                    </Button>
                  ) : (
                    <Button
                      variant="danger"
                      size="md"
                      onClick={handleStopRecording}
                      leftIcon={<Square className="w-4 h-4 fill-current" />}
                      className="text-sm sm:text-base font-semibold py-2.5 px-6 shadow-md"
                    >
                      Stop Recording
                    </Button>
                  )}

                  {transcriptText && !evalResult && (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={handleResetAnswer}
                      disabled={isEvaluating || recordingState === 'RECORDING'}
                      leftIcon={<RotateCcw className="w-3.5 h-3.5" />}
                      className="text-sm font-medium"
                    >
                      Clear
                    </Button>
                  )}

                  {recordingState !== 'RECORDING' && audioChunksRef.current.length > 0 && !evalResult && (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={triggerAiTranscription}
                      disabled={isAiTranscribing || isEvaluating}
                      leftIcon={
                        isAiTranscribing ? (
                          <Loader2 className="w-3.5 h-3.5 animate-spin text-teal" />
                        ) : (
                          <Sparkles className="w-3.5 h-3.5 text-teal" />
                        )
                      }
                      className="text-xs sm:text-sm font-semibold border-teal/40 text-teal hover:bg-teal-light/20"
                    >
                      {isAiTranscribing ? 'AI Capturing Audio...' : '✨ AI Audio Enhance'}
                    </Button>
                  )}

                  {!evalResult && (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={handleSkipQuestion}
                      disabled={isEvaluating || isSkipping || recordingState === 'RECORDING'}
                      isLoading={isSkipping}
                      leftIcon={<SkipForward className="w-3.5 h-3.5 text-mutedSlate" />}
                      className="text-sm font-medium hover:border-status-warning hover:text-status-warning"
                    >
                      Skip Question
                    </Button>
                  )}
                </div>

                {/* Instant Submit Button */}
                <Button
                  variant="primary"
                  size="md"
                  disabled={isSubmitDisabled}
                  isLoading={isEvaluating}
                  onClick={handleSubmitAnswer}
                  rightIcon={<Send className="w-4 h-4" />}
                  className="text-sm sm:text-base font-bold shadow-teal-glow py-2.5 px-6"
                >
                  {isEvaluating ? 'Evaluating your answer...' : 'Submit Answer for AI Review'}
                </Button>
              </div>
            </div>
          ) : (
            /* Typed Fallback Area */
            <div className="space-y-4">
              <span className="text-sm font-bold text-charcoal dark:text-white block">
                Type Your Written Response:
              </span>
              <textarea
                value={typedAnswer}
                onChange={(e) => setTypedAnswer(e.target.value)}
                disabled={!!evalResult || isEvaluating}
                placeholder="Type your structured engineering answer here..."
                rows={6}
                className="w-full text-sm sm:text-base p-4 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/30 dark:bg-surface-darkSubtle/50 text-charcoal dark:text-white focus:outline-none focus:border-teal leading-relaxed disabled:opacity-75"
              />

              <div className="flex items-center justify-between gap-3 pt-2">
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => setTypedAnswer('')}
                  disabled={!typedAnswer || isEvaluating || !!evalResult}
                  leftIcon={<RotateCcw className="w-3.5 h-3.5" />}
                  className="text-sm"
                >
                  Clear Text
                </Button>

                <Button
                  variant="primary"
                  size="md"
                  disabled={isSubmitDisabled}
                  isLoading={isEvaluating}
                  onClick={handleSubmitAnswer}
                  rightIcon={<Send className="w-4 h-4" />}
                  className="text-sm sm:text-base font-bold shadow-teal-glow py-2.5 px-6"
                >
                  {isEvaluating ? 'Evaluating your answer...' : 'Submit Answer for AI Review'}
                </Button>
              </div>
            </div>
          )}

          {/* Submission Error Banner */}
          {evalError && (
            <div className="p-3.5 rounded-card bg-status-error-bg/90 dark:bg-status-error-bg/30 border border-status-error/40 text-status-error text-xs sm:text-sm font-semibold flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <AlertCircle className="w-4 h-4 shrink-0" />
                <span>{evalError}</span>
              </div>
              <Button
                variant="outline"
                size="sm"
                onClick={handleSubmitAnswer}
                disabled={isEvaluating}
                className="text-xs py-1 border-status-error text-status-error hover:bg-status-error/10"
              >
                Retry Submission
              </Button>
            </div>
          )}
        </Card>

        {/* Evaluation Feedback Display */}
        {evalResult && (
          <Card className="space-y-6 border-teal/40 dark:border-teal/30 bg-teal-subtle/20 dark:bg-surface-darkCard shadow-soft-md animate-in fade-in-0 duration-300">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-coolGray-border dark:border-coolGray-darkBorder pb-4">
              <div className="flex items-center gap-2.5">
                <div className="p-1.5 rounded-full bg-status-success/20 text-status-success">
                  <CheckCircle2 className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base sm:text-lg font-bold text-navy dark:text-white">
                    AI Evaluation &amp; Feedback
                  </h3>
                  <span className="text-xs text-mutedSlate dark:text-slate-400">
                    Question {question.sequenceNumber} evaluated
                  </span>
                </div>
              </div>

              {evalResult.feedback?.overallScore && (
                <div className="flex items-center gap-2 bg-white dark:bg-surface-darkSubtle px-4 py-2 rounded-btn border border-teal/30 shadow-sm">
                  <span className="text-xs font-semibold text-mutedSlate dark:text-slate-400">Overall Score:</span>
                  <span className="text-lg font-extrabold text-teal">
                    {evalResult.feedback.overallScore}/10
                  </span>
                </div>
              )}
            </div>

            {/* Strengths & Missing Concepts */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs sm:text-sm">
              {evalResult.feedback?.strengths && evalResult.feedback.strengths.length > 0 && (
                <div className="p-4 rounded-xl bg-status-success/10 border border-status-success/20 space-y-2">
                  <span className="font-bold text-status-success flex items-center gap-1.5">
                    <CheckCircle2 className="w-4 h-4" /> Strong Aspects:
                  </span>
                  <ul className="list-disc list-inside space-y-1 text-charcoal dark:text-slate-200">
                    {evalResult.feedback.strengths.map((str, idx) => (
                      <li key={idx}>{str}</li>
                    ))}
                  </ul>
                </div>
              )}

              {evalResult.feedback?.missingConcepts && evalResult.feedback.missingConcepts.length > 0 && (
                <div className="p-4 rounded-xl bg-status-warning-bg/40 border border-status-warning/30 space-y-2">
                  <span className="font-bold text-status-warning flex items-center gap-1.5">
                    <AlertCircle className="w-4 h-4" /> Opportunities for Improvement:
                  </span>
                  <ul className="list-disc list-inside space-y-1 text-charcoal dark:text-slate-200">
                    {evalResult.feedback.missingConcepts.map((mis, idx) => (
                      <li key={idx}>{mis}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            {/* Explanation & Model Answer */}
            {evalResult.feedback?.explanation && (
              <div className="p-4 rounded-xl bg-white dark:bg-surface-darkSubtle border border-coolGray-border dark:border-coolGray-darkBorder space-y-1 text-xs sm:text-sm">
                <span className="font-bold text-navy dark:text-white block">Detailed Assessment:</span>
                <p className="text-slate-700 dark:text-slate-300 leading-relaxed font-normal">
                  {evalResult.feedback.explanation}
                </p>
              </div>
            )}

            {evalResult.feedback?.improvedAnswer && (
              <div className="p-4 rounded-xl bg-teal-subtle/50 dark:bg-teal/10 border border-teal/30 space-y-1 text-xs sm:text-sm">
                <span className="font-bold text-teal-dark dark:text-teal block">Exemplary Answer Structure:</span>
                <p className="text-slate-700 dark:text-slate-300 leading-relaxed font-normal">
                  {evalResult.feedback.improvedAnswer}
                </p>
              </div>
            )}

            {/* Navigation Button */}
            <div className="flex justify-end pt-2">
              <Button
                variant="primary"
                size="md"
                onClick={handleNextQuestion}
                rightIcon={<ArrowRight className="w-4 h-4" />}
                className="text-sm sm:text-base font-bold shadow-teal-glow py-2.5 px-6"
              >
                {question.sequenceNumber < question.totalQuestions ? 'Next Question' : 'Complete Interview & View Results'}
              </Button>
            </div>
          </Card>
        )}
      </div>

      {/* Mic Diagnostic Modal */}
      <MicTestModal isOpen={isMicTestOpen} onClose={() => setIsMicTestOpen(false)} />
    </StepLayout>
  );
};
