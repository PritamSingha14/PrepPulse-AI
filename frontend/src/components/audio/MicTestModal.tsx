import React, { useState, useRef, useEffect } from 'react';
import { Mic, Square, Play, CheckCircle2, AlertTriangle, X, Volume2, Globe, Zap } from 'lucide-react';
import { Button } from '../common/Button';

interface MicTestModalProps {
  isOpen: boolean;
  onClose: () => void;
  defaultAccent?: string;
  defaultBoost?: number;
}

export const MicTestModal: React.FC<MicTestModalProps> = ({
  isOpen,
  onClose,
  defaultAccent = 'en-IN',
  defaultBoost = 2.0,
}) => {
  const [isTesting, setIsTesting] = useState(false);
  const [testVolume, setTestVolume] = useState(0);
  const [testSpeech, setTestSpeech] = useState('');
  const [testAccent, setTestAccent] = useState(defaultAccent);
  const [testBoost, setTestBoost] = useState(defaultBoost);
  const [recordedAudioUrl, setRecordedAudioUrl] = useState<string | null>(null);
  const [isPlayingAudio, setIsPlayingAudio] = useState(false);
  const [testError, setTestError] = useState<string | null>(null);

  const streamRef = useRef<MediaStream | null>(null);
  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const audioChunksRef = useRef<Blob[]>([]);
  const audioContextRef = useRef<AudioContext | null>(null);
  const gainNodeRef = useRef<GainNode | null>(null);
  const animationRef = useRef<number | null>(null);
  const recognitionRef = useRef<any>(null);
  const audioPlayerRef = useRef<HTMLAudioElement | null>(null);

  const stopAll = () => {
    if (animationRef.current) {
      cancelAnimationFrame(animationRef.current);
      animationRef.current = null;
    }
    if (mediaRecorderRef.current && mediaRecorderRef.current.state !== 'inactive') {
      try {
        mediaRecorderRef.current.stop();
      } catch {}
    }
    if (recognitionRef.current) {
      try {
        recognitionRef.current.stop();
      } catch {}
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    if (audioContextRef.current && audioContextRef.current.state !== 'closed') {
      try {
        audioContextRef.current.close();
      } catch {}
    }
    audioContextRef.current = null;
    gainNodeRef.current = null;
    setIsTesting(false);
  };

  useEffect(() => {
    if (!isOpen) {
      stopAll();
      setRecordedAudioUrl(null);
      setTestSpeech('');
      setTestVolume(0);
      setTestError(null);
    }
  }, [isOpen]);

  const startTest = async () => {
    setTestError(null);
    setTestSpeech('');
    setRecordedAudioUrl(null);
    audioChunksRef.current = [];

    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: {
          echoCancellation: true,
          autoGainControl: true,
          noiseSuppression: false,
          sampleRate: 48000,
        },
      });
      streamRef.current = stream;

      // AudioContext with Preamplifier Gain Node
      const AudioCtx = window.AudioContext || (window as any).webkitAudioContext;
      const audioCtx = new AudioCtx();
      audioContextRef.current = audioCtx;

      const gainNode = audioCtx.createGain();
      gainNode.gain.setValueAtTime(testBoost, audioCtx.currentTime);
      gainNodeRef.current = gainNode;

      const compressor = audioCtx.createDynamicsCompressor();
      compressor.threshold.setValueAtTime(-50, audioCtx.currentTime);
      compressor.knee.setValueAtTime(40, audioCtx.currentTime);
      compressor.ratio.setValueAtTime(12, audioCtx.currentTime);

      const analyser = audioCtx.createAnalyser();
      analyser.fftSize = 256;
      analyser.smoothingTimeConstant = 0.35;

      const source = audioCtx.createMediaStreamSource(stream);
      source.connect(gainNode);
      gainNode.connect(compressor);
      compressor.connect(analyser);

      const destination = audioCtx.createMediaStreamDestination();
      compressor.connect(destination);

      const bufferLength = analyser.frequencyBinCount;
      const dataArray = new Uint8Array(bufferLength);
      const timeArray = new Uint8Array(bufferLength);

      const loop = () => {
        analyser.getByteFrequencyData(dataArray);
        analyser.getByteTimeDomainData(timeArray);

        // High-sensitivity RMS calculation
        let sumSquares = 0;
        for (let i = 0; i < timeArray.length; i++) {
          const deviation = (timeArray[i] - 128) / 128.0;
          sumSquares += deviation * deviation;
        }
        const rms = Math.sqrt(sumSquares / timeArray.length);

        let rmsVol = 0;
        if (rms > 0.002) {
          rmsVol = Math.min(100, Math.round(Math.pow(rms / 0.30, 0.48) * 100));
        }

        let sum = 0;
        for (let i = 0; i < bufferLength; i++) sum += dataArray[i];
        const avg = sum / bufferLength;
        const freqVol = Math.min(100, Math.round(Math.pow(avg / 120.0, 0.6) * 100));

        setTestVolume(Math.max(rmsVol, freqVol));
        animationRef.current = requestAnimationFrame(loop);
      };
      loop();

      // MediaRecorder to record audio for playback test
      const mediaRecorder = new MediaRecorder(destination.stream);
      mediaRecorderRef.current = mediaRecorder;
      mediaRecorder.ondataavailable = (e) => {
        if (e.data && e.data.size > 0) {
          audioChunksRef.current.push(e.data);
        }
      };
      mediaRecorder.onstop = () => {
        const blob = new Blob(audioChunksRef.current, { type: 'audio/webm' });
        const url = URL.createObjectURL(blob);
        setRecordedAudioUrl(url);
      };
      mediaRecorder.start(250);

      // Test Web Speech Recognition
      const SpeechRecognition =
        (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
      if (SpeechRecognition) {
        const recognition = new SpeechRecognition();
        recognition.continuous = true;
        recognition.interimResults = true;
        recognition.lang = testAccent;
        recognition.onresult = (e: any) => {
          let text = '';
          for (let i = 0; i < e.results.length; i++) {
            text += e.results[i][0].transcript + ' ';
          }
          setTestSpeech(text.trim());
        };
        recognition.onerror = () => {};
        try {
          recognition.start();
          recognitionRef.current = recognition;
        } catch {}
      }

      setIsTesting(true);
    } catch (err: any) {
      setTestError(err.message || 'Microphone access denied or input device not found');
      stopAll();
    }
  };

  const stopTest = () => {
    stopAll();
  };

  const playRecordedSample = () => {
    if (!recordedAudioUrl) return;
    if (audioPlayerRef.current) {
      audioPlayerRef.current.currentTime = 0;
      audioPlayerRef.current.play();
      setIsPlayingAudio(true);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-navy-dark/70 backdrop-blur-sm animate-in fade-in-0 duration-200">
      <div className="relative w-full max-w-md rounded-2xl bg-white dark:bg-surface-darkCard border border-coolGray-border dark:border-coolGray-darkBorder shadow-2xl p-6 space-y-4">
        <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-teal-light dark:bg-teal/20 text-teal flex items-center justify-center font-bold">
              <Mic className="w-4 h-4 text-teal" />
            </div>
            <h3 className="text-base font-bold text-navy dark:text-white">Microphone Diagnostic Test</h3>
          </div>
          <button
            onClick={onClose}
            className="p-1 rounded-lg text-mutedSlate hover:text-navy dark:hover:text-white hover:bg-surface-subtle dark:hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <p className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400">
          Speak a few words to confirm input volume levels, test speech recognition, and play back your amplified voice.
        </p>

        {testError && (
          <div className="p-3 rounded-xl bg-status-error-bg/30 border border-status-error/30 text-status-error text-xs flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            <span>{testError}</span>
          </div>
        )}

        {/* Configuration for Accent & Boost */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <div className="space-y-1">
            <span className="text-mutedSlate dark:text-slate-400 font-semibold flex items-center gap-1">
              <Globe className="w-3 h-3 text-teal" /> Accent Model:
            </span>
            <select
              value={testAccent}
              onChange={(e) => setTestAccent(e.target.value)}
              disabled={isTesting}
              className="w-full p-2 rounded-lg border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100 font-medium text-xs focus:outline-none focus:border-teal cursor-pointer"
            >
              <option value="en-IN" className="bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100">🇮🇳 English (India) - Tuned for Indian English</option>
              <option value="en-US" className="bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100">🇺🇸 English (US) - Standard American</option>
              <option value="en-GB" className="bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100">🇬🇧 English (UK) - British / Commonwealth</option>
            </select>
            <p className="text-[10px] text-mutedSlate dark:text-slate-400">Calibrates recognition to your pronunciation style.</p>
          </div>

          <div className="space-y-1">
            <span className="text-mutedSlate dark:text-slate-400 font-semibold flex items-center gap-1">
              <Zap className="w-3 h-3 text-amber-500" /> Voice Power Boost:
            </span>
            <select
              value={testBoost}
              onChange={(e) => setTestBoost(Number(e.target.value))}
              disabled={isTesting}
              className="w-full p-2 rounded-lg border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100 font-medium text-xs focus:outline-none focus:border-teal cursor-pointer"
            >
              <option value={1.0} className="bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100">1.0x (Normal) - Default volume</option>
              <option value={2.0} className="bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100">⚡ 2.0x (Soft Voice) - Amplifies quiet speech</option>
              <option value={3.5} className="bg-white dark:bg-[#121212] text-slate-900 dark:text-slate-100">🚀 3.5x (Ultra Boost) - For weak laptop mics</option>
            </select>
            <p className="text-[10px] text-mutedSlate dark:text-slate-400">Amplifies low-volume audio before processing.</p>
          </div>
        </div>

        {/* Live Visualizer Bar */}
        <div className="space-y-2 p-3.5 rounded-xl bg-surface-subtle dark:bg-surface-darkSubtle border border-coolGray-border dark:border-coolGray-darkBorder">
          <div className="flex items-center justify-between text-xs font-semibold">
            <span className="text-charcoal dark:text-slate-300">Live Input Sound Level:</span>
            <span className={`font-mono font-bold ${testVolume > 3 ? 'text-status-success' : 'text-mutedSlate'}`}>
              {testVolume}%
            </span>
          </div>
          <div className="w-full h-3 bg-slate-200 dark:bg-slate-700 rounded-full overflow-hidden">
            <div
              className={`h-full transition-all duration-75 ${
                testVolume > 3
                  ? 'bg-gradient-to-r from-teal to-emerald-400'
                  : 'bg-mutedSlate/40'
              }`}
              style={{ width: `${Math.min(100, testVolume * 1.5)}%` }}
            />
          </div>
          {testVolume > 3 && (
            <div className="flex items-center gap-1.5 text-[11px] text-status-success font-semibold pt-1">
              <CheckCircle2 className="w-3.5 h-3.5" />
              <span>Microphone signal active!</span>
            </div>
          )}
        </div>

        {/* Live speech transcription preview */}
        {testSpeech && (
          <div className="p-3 rounded-xl bg-teal-subtle/40 dark:bg-teal/10 border border-teal/20 text-xs text-navy dark:text-white space-y-1">
            <span className="text-[11px] font-bold text-teal block uppercase">Live Recognized Speech:</span>
            <p className="font-medium italic">"{testSpeech}"</p>
          </div>
        )}

        {/* Playback recorded audio */}
        {recordedAudioUrl && !isTesting && (
          <div className="p-3 rounded-xl bg-surface-subtle dark:bg-surface-darkSubtle border border-coolGray-border dark:border-coolGray-darkBorder flex items-center justify-between gap-3">
            <div className="flex items-center gap-2 text-xs text-navy dark:text-white">
              <Volume2 className="w-4 h-4 text-teal" />
              <span>Hear your test recording:</span>
            </div>
            <audio
              ref={audioPlayerRef}
              src={recordedAudioUrl}
              onEnded={() => setIsPlayingAudio(false)}
              className="hidden"
            />
            <Button
              variant="outline"
              size="sm"
              onClick={playRecordedSample}
              disabled={isPlayingAudio}
              leftIcon={<Play className="w-3.5 h-3.5 fill-current" />}
              className="text-xs py-1"
            >
              {isPlayingAudio ? 'Playing...' : 'Play Back'}
            </Button>
          </div>
        )}

        {/* Action Controls */}
        <div className="flex items-center justify-between gap-3 pt-2">
          {!isTesting ? (
            <Button
              variant="primary"
              size="md"
              onClick={startTest}
              leftIcon={<Mic className="w-4 h-4" />}
              className="w-full text-sm font-semibold shadow-teal-glow"
            >
              Start Microphone Test
            </Button>
          ) : (
            <Button
              variant="danger"
              size="md"
              onClick={stopTest}
              leftIcon={<Square className="w-4 h-4 fill-current" />}
              className="w-full text-sm font-semibold shadow-md"
            >
              Stop &amp; Hear Sample
            </Button>
          )}
        </div>
      </div>
    </div>
  );
};
