import React, { useEffect, useRef, useState } from 'react';
import { Mic, AlertTriangle, CheckCircle2, Activity } from 'lucide-react';

interface AudioVisualizerProps {
  stream: MediaStream | null;
  isRecording: boolean;
}

export const AudioVisualizer: React.FC<AudioVisualizerProps> = ({ stream, isRecording }) => {
  const [volumeLevel, setVolumeLevel] = useState<number>(0);
  const [hasDetectedSound, setHasDetectedSound] = useState<boolean>(false);
  const [isClipping, setIsClipping] = useState<boolean>(false);
  const [frequencies, setFrequencies] = useState<number[]>(new Array(16).fill(4));
  const audioContextRef = useRef<AudioContext | null>(null);
  const analyserRef = useRef<AnalyserNode | null>(null);
  const sourceRef = useRef<MediaStreamAudioSourceNode | null>(null);
  const gainNodeRef = useRef<GainNode | null>(null);
  const animationFrameRef = useRef<number | null>(null);
  const [silenceCount, setSilenceCount] = useState<number>(0);

  useEffect(() => {
    if (!stream || !isRecording) {
      setVolumeLevel(0);
      setIsClipping(false);
      setSilenceCount(0);
      setFrequencies(new Array(16).fill(4));
      if (audioContextRef.current && audioContextRef.current.state !== 'closed') {
        try {
          audioContextRef.current.close();
        } catch {}
      }
      audioContextRef.current = null;
      gainNodeRef.current = null;
      if (animationFrameRef.current) {
        cancelAnimationFrame(animationFrameRef.current);
        animationFrameRef.current = null;
      }
      return;
    }

    try {
      const AudioCtx = window.AudioContext || (window as any).webkitAudioContext;
      const audioCtx = new AudioCtx();
      audioContextRef.current = audioCtx;

      // High-resolution Analyser (256 FFT = 128 frequency bands covering full vocal range)
      const analyser = audioCtx.createAnalyser();
      analyser.fftSize = 256;
      analyser.smoothingTimeConstant = 0.35; // Fast, snappy response to capture every subtle sound
      analyserRef.current = analyser;

      // Software Pre-Amplifier Gain Node to ensure even quiet whispers are visible
      const gainNode = audioCtx.createGain();
      gainNode.gain.setValueAtTime(2.2, audioCtx.currentTime); // 2.2x digital preamp boost
      gainNodeRef.current = gainNode;

      const source = audioCtx.createMediaStreamSource(stream);
      sourceRef.current = source;
      source.connect(gainNode);
      gainNode.connect(analyser);

      const bufferLength = analyser.frequencyBinCount;
      const freqData = new Uint8Array(bufferLength);
      const timeData = new Uint8Array(bufferLength);
      let silentSeconds = 0;
      let lastCheck = performance.now();

      const updateMeter = (now: number) => {
        if (!analyserRef.current) return;
        analyserRef.current.getByteFrequencyData(freqData);
        analyserRef.current.getByteTimeDomainData(timeData);

        // 1. High-Sensitivity Root Mean Square (RMS) calculation from time domain
        // Silence = 128. Any perturbation, even soft breathing or faint whisper, registers.
        let sumSquares = 0;
        let peakSample = 128;
        for (let i = 0; i < timeData.length; i++) {
          const sample = timeData[i];
          if (Math.abs(sample - 128) > Math.abs(peakSample - 128)) {
            peakSample = sample;
          }
          const deviation = (sample - 128) / 128.0;
          sumSquares += deviation * deviation;
        }
        const rms = Math.sqrt(sumSquares / timeData.length);

        // 2. High-sensitivity non-linear volume mapping
        // Power curve amplifies quiet sounds (whisper RMS ~ 0.005 -> 10%+, normal talk ~ 50%)
        let volumePercent = 0;
        if (rms > 0.002) {
          volumePercent = Math.min(100, Math.round(Math.pow(rms / 0.30, 0.48) * 100));
        }

        // 3. Frequency bars calculation with perceptual boost curve
        const bars: number[] = [];
        const step = Math.floor(bufferLength / 16) || 1;
        let freqPeak = 0;

        for (let i = 0; i < 16; i++) {
          // Average a small cluster of bins for smoother visualizer
          let clusterSum = 0;
          let count = 0;
          for (let j = 0; j < step && i * step + j < bufferLength; j++) {
            clusterSum += freqData[i * step + j];
            count++;
          }
          const val = count > 0 ? clusterSum / count : 0;
          if (val > freqPeak) freqPeak = val;

          // Non-linear height scaling: even small frequency signals (val ~ 8) yield ~9-11px height
          const barHeight = val > 2
            ? Math.min(42, Math.round(Math.pow(val / 255.0, 0.52) * 38) + 4)
            : 4;
          bars.push(barHeight);
        }

        // Secondary volume reinforcement from frequency data for quiet consonant sounds (s, th, f)
        const freqAvg = freqData.reduce((acc, curr) => acc + curr, 0) / bufferLength;
        const freqVolume = Math.min(100, Math.round(Math.pow(freqAvg / 120.0, 0.6) * 100));
        const effectiveVolume = Math.max(volumePercent, freqVolume);

        const isClipped = peakSample >= 253 || peakSample <= 2;

        setVolumeLevel(effectiveVolume);
        setIsClipping(isClipped);
        setFrequencies(bars);

        // Even smallest sound (> 0.5% or rms > 0.003) triggers active sound detection
        if (effectiveVolume >= 1 || rms > 0.003) {
          setHasDetectedSound(true);
          silentSeconds = 0;
          setSilenceCount(0);
        } else {
          if (now - lastCheck >= 1000) {
            silentSeconds += 1;
            setSilenceCount(silentSeconds);
            lastCheck = now;
          }
        }

        animationFrameRef.current = requestAnimationFrame(updateMeter);
      };

      animationFrameRef.current = requestAnimationFrame(updateMeter);
    } catch (err) {
      console.warn('Audio visualizer error:', err);
    }

    return () => {
      if (animationFrameRef.current) {
        cancelAnimationFrame(animationFrameRef.current);
        animationFrameRef.current = null;
      }
      if (audioContextRef.current && audioContextRef.current.state !== 'closed') {
        try {
          audioContextRef.current.close();
        } catch {}
      }
      audioContextRef.current = null;
      gainNodeRef.current = null;
    };
  }, [stream, isRecording]);

  useEffect(() => {
    if (isRecording) {
      setHasDetectedSound(false);
      setSilenceCount(0);
      setIsClipping(false);
    }
  }, [isRecording]);

  if (!isRecording) return null;

  const isSilentHardware = silenceCount >= 6 && !hasDetectedSound && volumeLevel < 1;

  return (
    <div className="p-3.5 rounded-xl border border-teal/40 bg-surface-subtle/80 dark:bg-[#0A0A0A]/95 space-y-3 transition-all animate-in fade-in-0 duration-150 shadow-sm">
      <div className="flex items-center justify-between gap-3 flex-wrap">
        <div className="flex items-center gap-2">
          <div
            className={`p-1.5 rounded-full transition-colors ${
              isClipping
                ? 'bg-status-error/20 text-status-error animate-ping'
                : volumeLevel >= 1
                ? 'bg-status-success/20 text-status-success animate-pulse'
                : 'bg-coolGray-border/30 text-mutedSlate'
            }`}
          >
            <Mic className="w-3.5 h-3.5" />
          </div>
          <span className="text-xs font-bold text-navy dark:text-white">Microphone Sound Level:</span>
          <span
            className={`text-[11px] font-mono px-2 py-0.5 rounded-full font-bold transition-all ${
              isClipping
                ? 'bg-status-error/20 text-status-error'
                : volumeLevel >= 1
                ? 'bg-status-success/20 text-status-success'
                : 'bg-slate-200 dark:bg-slate-700 text-mutedSlate'
            }`}
          >
            {volumeLevel}%
          </span>
          <span className="text-[10px] text-mutedSlate/80 dark:text-slate-400 hidden sm:inline">
            (High-Sensitivity RMS Sensor)
          </span>
        </div>

        {volumeLevel >= 1 ? (
          <div className="flex items-center gap-1.5 text-xs font-semibold text-status-success bg-status-success/15 px-2.5 py-0.5 rounded-full border border-status-success/30 shadow-[0_0_8px_rgba(34,197,94,0.15)]">
            <CheckCircle2 className="w-3 h-3 text-status-success" />
            <span>Sound Detected</span>
          </div>
        ) : (
          <div className="flex items-center gap-1.5 text-xs text-mutedSlate dark:text-slate-400">
            <Activity className="w-3.5 h-3.5 text-teal animate-pulse" />
            <span>Listening for voice & small sounds...</span>
          </div>
        )}
      </div>

      {/* Dynamic Animated Equalizer Bars - High Sensitivity */}
      <div className="flex items-end justify-center gap-1.5 h-12 bg-white/70 dark:bg-[#121212]/90 p-2 rounded-lg border border-teal/20 dark:border-white/[0.1] shadow-inner">
        {frequencies.map((height, idx) => (
          <div
            key={idx}
            className={`w-2 sm:w-2.5 rounded-t-sm transition-all duration-75 ${
              isClipping
                ? 'bg-status-error shadow-[0_0_6px_rgba(239,68,68,0.7)]'
                : volumeLevel >= 1
                ? 'bg-gradient-to-t from-teal to-emerald-400 shadow-[0_0_6px_rgba(20,184,166,0.6)]'
                : 'bg-coolGray-border dark:bg-slate-700 opacity-40'
            }`}
            style={{
              height: `${Math.max(4, height)}px`,
            }}
          />
        ))}
      </div>

      {/* Warning only if strictly 0% for > 6 seconds */}
      {isSilentHardware && (
        <div className="p-2.5 rounded-lg bg-status-warning-bg/90 dark:bg-status-warning-bg/25 border border-status-warning/40 text-status-warning text-xs flex items-center gap-2">
          <AlertTriangle className="w-4 h-4 shrink-0" />
          <span>Microphone volume is 0%. Verify your physical mic mute switch or Windows microphone volume.</span>
        </div>
      )}
    </div>
  );
};
