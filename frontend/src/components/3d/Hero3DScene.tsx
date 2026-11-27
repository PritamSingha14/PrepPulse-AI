import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import {
  Mic,
  Video,
  PhoneOff,
  Check,
  Clock,
  RotateCcw
} from 'lucide-react';

export interface Hero3DSceneProps {
  onStartPractice?: () => void;
}

export const Hero3DScene: React.FC<Hero3DSceneProps> = ({ onStartPractice }) => {
  const mountRef = useRef<HTMLDivElement>(null);
  const containerRef = useRef<HTMLDivElement>(null);

  // Interactive mouse parallax state
  const [mousePos, setMousePos] = useState({ x: 0, y: 0 });
  const [isHovered, setIsHovered] = useState(false);

  // Live simulation states
  const [evaluationScore, setEvaluationScore] = useState(0);
  const [activeQuestionIdx, setActiveQuestionIdx] = useState(0);
  const [timerSeconds, setTimerSeconds] = useState(134); // starts at 02:14
  const [isMicMuted, setIsMicMuted] = useState(false);
  const [isBlinking, setIsBlinking] = useState(false);
  const [activeBookHover, setActiveBookHover] = useState<string | null>(null);

  const SAMPLE_QUESTIONS = [
    "Can you explain the design of a scalable web application you've built?",
    "How do you handle transactional rollback across microservices without distributed locks?",
    "Walk me through how you optimized database indexes to reduce query latency by 60%."
  ];

  // Animate evaluation score counting from 0 to 94%
  useEffect(() => {
    let current = 0;
    const target = 94;
    const timer = setInterval(() => {
      current += 2;
      if (current >= target) {
        setEvaluationScore(target);
        clearInterval(timer);
      } else {
        setEvaluationScore(current);
      }
    }, 30);
    return () => clearInterval(timer);
  }, []);

  // Ticking interview timer (starts at 02:14 and ticks forward)
  useEffect(() => {
    const interval = setInterval(() => {
      setTimerSeconds(prev => prev + 1);
    }, 1000);
    return () => clearInterval(interval);
  }, []);

  const formatTimer = (totalSec: number) => {
    const mins = Math.floor(totalSec / 60);
    const secs = totalSec % 60;
    return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  };

  // Natural interviewer eye blinking (blinks every 3.5 to 5 seconds)
  useEffect(() => {
    const triggerBlink = () => {
      setIsBlinking(true);
      setTimeout(() => {
        setIsBlinking(false);
      }, 180);
    };

    const blinkInterval = setInterval(() => {
      if (Math.random() > 0.3) {
        triggerBlink();
      }
    }, 3800);

    return () => clearInterval(blinkInterval);
  }, []);

  // Three.js WebGL 3D Background Lighting & Floating Sunlight Motes
  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const width = container.clientWidth || 800;
    const height = container.clientHeight || 460;

    // 1. Scene & Camera
    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 1000);
    camera.position.set(0, 0, 7.5);

    // 2. WebGL Renderer with High DPI
    const renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
    renderer.setSize(width, height);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    container.appendChild(renderer.domElement);

    // 3. Lighting Setup (Natural warm daylight + teal bounce light)
    const ambientLight = new THREE.AmbientLight(0xfff9ef, 1.4);
    scene.add(ambientLight);

    const sunLight = new THREE.DirectionalLight(0xfff4e0, 2.2);
    sunLight.position.set(-6, 8, 6);
    scene.add(sunLight);

    const tealBounce = new THREE.PointLight(0x0d9488, 2.0, 15);
    tealBounce.position.set(4, -2, 3);
    scene.add(tealBounce);

    const warmAccent = new THREE.PointLight(0xf59e0b, 1.2, 10);
    warmAccent.position.set(-4, 3, 2);
    scene.add(warmAccent);

    // 4. Floating 3D Sunlight Dust Motes (Particle System)
    const particleCount = 50;
    const geometry = new THREE.BufferGeometry();
    const positions = new Float32Array(particleCount * 3);
    const speeds = new Float32Array(particleCount);

    for (let i = 0; i < particleCount; i++) {
      positions[i * 3] = (Math.random() - 0.5) * 11;
      positions[i * 3 + 1] = (Math.random() - 0.5) * 6.5;
      positions[i * 3 + 2] = (Math.random() - 0.5) * 6;
      speeds[i] = 0.002 + Math.random() * 0.004;
    }

    geometry.setAttribute('position', new THREE.BufferAttribute(positions, 3));

    const particleMaterial = new THREE.PointsMaterial({
      color: 0x14b8a6,
      size: 0.065,
      transparent: true,
      opacity: 0.65,
      blending: THREE.AdditiveBlending,
    });

    const particles = new THREE.Points(geometry, particleMaterial);
    scene.add(particles);

    // 5. Animation Loop with Parallax Tracking
    let animationFrameId: number;
    let targetRotX = 0;
    let targetRotY = 0;

    const animate = () => {
      animationFrameId = requestAnimationFrame(animate);

      targetRotX = mousePos.y * 0.15;
      targetRotY = mousePos.x * 0.25;

      camera.position.x += (targetRotY - camera.position.x) * 0.05;
      camera.position.y += (-targetRotX - camera.position.y) * 0.05;
      camera.lookAt(0, 0, 0);

      const posArray = geometry.attributes.position.array as Float32Array;
      for (let i = 0; i < particleCount; i++) {
        posArray[i * 3 + 1] += speeds[i];
        if (posArray[i * 3 + 1] > 3.2) {
          posArray[i * 3 + 1] = -3.2;
        }
      }
      geometry.attributes.position.needsUpdate = true;

      particles.rotation.y += 0.001;

      renderer.render(scene, camera);
    };

    animate();

    const handleResize = () => {
      if (!container) return;
      const newW = container.clientWidth;
      const newH = container.clientHeight;
      camera.aspect = newW / newH;
      camera.updateProjectionMatrix();
      renderer.setSize(newW, newH);
    };

    window.addEventListener('resize', handleResize);

    return () => {
      cancelAnimationFrame(animationFrameId);
      window.removeEventListener('resize', handleResize);
      if (container && renderer.domElement) {
        container.removeChild(renderer.domElement);
      }
      renderer.dispose();
      geometry.dispose();
      particleMaterial.dispose();
    };
  }, [mousePos]);

  const handleMouseMove = (e: React.MouseEvent<HTMLDivElement>) => {
    if (!containerRef.current) return;
    const rect = containerRef.current.getBoundingClientRect();
    const x = (e.clientX - rect.left) / rect.width - 0.5;
    const y = (e.clientY - rect.top) / rect.height - 0.5;
    setMousePos({ x, y });
  };

  return (
    <div
      ref={containerRef}
      onMouseMove={handleMouseMove}
      onMouseEnter={() => setIsHovered(true)}
      onMouseLeave={() => {
        setIsHovered(false);
        setMousePos({ x: 0, y: 0 });
      }}
      className="relative w-full max-w-3xl xl:max-w-4xl select-none group"
      style={{ perspective: '1400px' }}
    >
      {/* 3D WebGL Canvas Layer (Floating sunlight particles & ambient depth) */}
      <div
        ref={mountRef}
        className="absolute inset-0 pointer-events-none z-10 overflow-hidden rounded-[28px] sm:rounded-[36px]"
      />

      {/* Ambient Breathing Glow Aura (Nuxt Emerald Glow in Dark Mode) */}
      <div className="absolute -inset-4 sm:-inset-6 rounded-[36px] bg-gradient-to-tr from-teal/20 via-emerald-400/15 to-transparent dark:from-[#00DC82]/25 dark:via-emerald-500/15 dark:to-transparent blur-2xl opacity-80 -z-10 animate-glow-pulse" />

      {/* Main 3D Card Shell with Real-Time Parallax Tilt */}
      <div
        style={{
          transform: isHovered
            ? `perspective(1400px) rotateY(${mousePos.x * 10}deg) rotateX(${-mousePos.y * 10}deg) scale3d(1.015, 1.015, 1.015)`
            : 'perspective(1400px) rotateY(0deg) rotateX(0deg) scale3d(1, 1, 1)',
          transition: isHovered ? 'transform 0.1s ease-out' : 'transform 0.6s cubic-bezier(0.16, 1, 0.3, 1)',
          transformStyle: 'preserve-3d',
        }}
        className="relative w-full rounded-[28px] sm:rounded-[36px] overflow-hidden shadow-soft-2xl border border-white/80 dark:border-white/[0.08] bg-[#FAF8F5]/90 dark:bg-[#0A0A0A]/95 backdrop-blur-md"
      >
        {/* ========================================================================= */}
        {/* 3D SCENE BACKGROUND & CHARACTERS (High-DPI 1350x730 2x Asset)             */}
        {/* ========================================================================= */}
        <div className="relative w-full overflow-hidden">
          <img
            src="/images/hero-3d-scene-2x.png"
            alt="PrepPulse 3D AI Interview Scene"
            className="w-full h-auto object-cover rounded-[28px] sm:rounded-[36px] transition-transform duration-700 group-hover:scale-[1.01]"
          />

          {/* Natural Eye Blinking Overlay for 3D Interviewer */}
          {isBlinking && (
            <div
              style={{ transform: 'translateZ(25px)' }}
              className="absolute top-[28.5%] left-[50.8%] -translate-x-1/2 w-7 sm:w-8 h-1.5 bg-[#4B382A] rounded-full blur-[0.2px] pointer-events-none transition-opacity"
            />
          )}

          {/* Candidate Subtle Typing Motion Indicator */}
          <div
            style={{ transform: 'translateZ(15px)' }}
            className="absolute bottom-[18%] left-[61%] w-2.5 h-2.5 rounded-full bg-teal/70 dark:bg-[#00DC82] animate-ping pointer-events-none"
          />
        </div>

        {/* ========================================================================= */}
        {/* FLOATING 3D INTERACTIVE QUESTION BUBBLE (Non-overlapping, Left of Monitor)*/}
        {/* ========================================================================= */}
        <div
          style={{ transform: 'translateZ(45px)' }}
          onClick={() => setActiveQuestionIdx((activeQuestionIdx + 1) % SAMPLE_QUESTIONS.length)}
          className="absolute top-[14%] left-[28%] sm:left-[30%] max-w-[210px] sm:max-w-[250px] md:max-w-[275px] p-2.5 sm:p-3 rounded-2xl bg-white/95 dark:bg-[#0F0F0F]/95 backdrop-blur-md border border-white/90 dark:border-white/[0.1] shadow-soft-md animate-float-card cursor-pointer hover:border-teal/60 hover:dark:border-[#00DC82]/50 transition-all z-20 group/bubble"
          title="Click to cycle interview question"
        >
          <div className="flex items-start gap-2">
            <div className="w-5 h-5 sm:w-6 sm:h-6 rounded-lg bg-teal-50 dark:bg-[#00DC82]/15 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shrink-0 mt-0.5">
              <span className="font-bold text-[11px] sm:text-xs">Q</span>
            </div>
            <div className="space-y-0.5 sm:space-y-1">
              <p className="text-[11px] sm:text-[12.5px] font-semibold text-[#0F172A] dark:text-white leading-snug line-clamp-3">
                "{SAMPLE_QUESTIONS[activeQuestionIdx]}"
              </p>
              <div className="flex items-center justify-between text-[9px] sm:text-[10px] text-mutedSlate dark:text-[#A1A1AA] font-medium pt-0.5">
                <span className="text-[#0D9488] dark:text-[#00DC82] font-bold">Prompt {activeQuestionIdx + 1}/3</span>
                <span className="flex items-center gap-0.5 group-hover/bubble:text-[#0D9488] group-hover/bubble:dark:text-[#00DC82] transition-colors">
                  <RotateCcw className="w-2.5 h-2.5" /> Next
                </span>
              </div>
            </div>
          </div>
        </div>

        {/* ========================================================================= */}
        {/* LIVE AUDIO WAVEFORM & TIMER OVERLAY                                       */}
        {/* ========================================================================= */}
        <div
          style={{ transform: 'translateZ(38px)' }}
          className="absolute top-[40%] sm:top-[38%] left-[44%] sm:left-[45%] hidden sm:flex items-center gap-2 bg-white/90 dark:bg-[#0F0F0F]/95 px-2.5 sm:px-3 py-1 sm:py-1.5 rounded-full backdrop-blur-md shadow-soft-xs border border-teal/20 dark:border-white/[0.1] z-20"
        >
          {/* Pulsing Live Recording Dot */}
          <div className="flex items-center gap-1.5">
            <span className="w-2 h-2 rounded-full bg-emerald-500 dark:bg-[#00DC82] animate-ping" />
            <span className="text-[9px] sm:text-[10px] font-bold uppercase tracking-wider text-emerald-600 dark:text-[#00DC82]">
              Live
            </span>
          </div>

          {/* Real-Time Animated Sound Frequency Bars */}
          <div className="flex items-center gap-0.5 h-3.5 px-0.5">
            {[6, 16, 11, 22, 14, 18, 9, 15, 20, 13].map((h, i) => (
              <span
                key={i}
                className="w-0.5 bg-emerald-500 dark:bg-[#00DC82] rounded-full animate-pulse"
                style={{
                  height: isMicMuted ? '3px' : `${h}px`,
                  animationDuration: `${0.45 + (i % 3) * 0.2}s`,
                  animationDelay: `${i * 70}ms`,
                }}
              />
            ))}
          </div>

          {/* Ticking Clock Timer */}
          <div className="text-[10px] sm:text-[11px] font-mono font-semibold text-mutedSlate dark:text-[#A1A1AA] flex items-center gap-1 border-l border-coolGray-border dark:border-white/[0.1] pl-1.5">
            <Clock className="w-3 h-3 text-teal dark:text-[#00DC82]" />
            <span>{formatTimer(timerSeconds)} / 10:00</span>
          </div>
        </div>

        {/* ========================================================================= */}
        {/* CALL CONTROL BUTTONS (Mic, Hangup, Video Controls)                        */}
        {/* ========================================================================= */}
        <div
          style={{ transform: 'translateZ(42px)' }}
          className="absolute bottom-[36%] left-[53%] -translate-x-1/2 hidden sm:flex items-center gap-2 z-20"
        >
          {/* Mic Button */}
          <button
            type="button"
            onClick={() => setIsMicMuted(!isMicMuted)}
            className={`w-7 h-7 sm:w-8 sm:h-8 rounded-full flex items-center justify-center text-white transition-all shadow-soft-xs hover:scale-110 ${
              isMicMuted ? 'bg-amber-500' : 'bg-emerald-500 dark:bg-[#00DC82] dark:text-[#000000]'
            }`}
            title={isMicMuted ? "Unmute Mic" : "Mute Mic"}
          >
            <Mic className="w-3.5 h-3.5" />
          </button>

          {/* Hangup Button */}
          <button
            type="button"
            onClick={onStartPractice}
            className="w-7 h-7 sm:w-8 sm:h-8 rounded-full bg-rose-500 flex items-center justify-center text-white transition-all shadow-soft-xs hover:scale-110"
            title="End or restart mock session"
          >
            <PhoneOff className="w-3.5 h-3.5" />
          </button>

          {/* Video Camera Button */}
          <button
            type="button"
            className="w-7 h-7 sm:w-8 sm:h-8 rounded-full bg-sky-500 flex items-center justify-center text-white transition-all shadow-soft-xs hover:scale-110"
            title="Video Camera Active"
          >
            <Video className="w-3.5 h-3.5" />
          </button>
        </div>

        {/* ========================================================================= */}
        {/* FLOATING 3D "LIVE EVALUATION" CARD (Top Right, Sleek & Non-Colliding)     */}
        {/* ========================================================================= */}
        <div
          style={{ transform: 'translateZ(50px)' }}
          className="absolute top-3.5 right-3.5 sm:top-5 sm:right-5 w-[145px] sm:w-[165px] md:w-[175px] animate-float-card hidden sm:block z-20"
        >
          <div className="p-2.5 sm:p-3.5 rounded-2xl bg-white/95 dark:bg-[#0F0F0F]/95 backdrop-blur-md border border-white/90 dark:border-white/[0.1] shadow-soft-lg text-left space-y-1.5 sm:space-y-2">
            <div className="flex items-center justify-between gap-1.5">
              <span className="text-[10px] sm:text-[11px] font-bold uppercase tracking-wider text-[#64748B] dark:text-[#A1A1AA]">
                Evaluation
              </span>
              {/* Animated Counting Score */}
              <div className="w-7 h-7 sm:w-8 sm:h-8 rounded-full bg-teal-50 dark:bg-[#00DC82]/15 border-2 border-[#0D9488] dark:border-[#00DC82] flex items-center justify-center shadow-soft-xs">
                <span className="text-[11px] sm:text-xs font-extrabold text-[#0D9488] dark:text-[#00DC82]">
                  {evaluationScore}%
                </span>
              </div>
            </div>

            {/* Checklist with clean checkmarks */}
            <div className="space-y-1 text-[10px] sm:text-[11px] font-semibold text-[#0F172A] dark:text-slate-200">
              <div className="flex items-center gap-1 text-emerald-600 dark:text-[#00DC82]">
                <Check className="w-3 h-3 stroke-[2.5]" />
                <span>Technical Depth</span>
              </div>
              <div className="flex items-center gap-1 text-emerald-600 dark:text-[#00DC82]">
                <Check className="w-3 h-3 stroke-[2.5]" />
                <span>Clarity</span>
              </div>
              <div className="flex items-center gap-1 text-emerald-600 dark:text-[#00DC82]">
                <Check className="w-3 h-3 stroke-[2.5]" />
                <span>Problem Solving</span>
              </div>
            </div>
          </div>
        </div>

        {/* ========================================================================= */}
        {/* TECHNICAL BOOKS STACK (Hover Highlights: DSA, System Design, Projects)    */}
        {/* ========================================================================= */}
        <div
          style={{ transform: 'translateZ(28px)' }}
          className="absolute bottom-3 right-3 sm:bottom-4 sm:right-4 hidden sm:flex items-center gap-1.5 px-3 py-1 sm:py-1.5 rounded-full bg-[#0F172A]/90 dark:bg-[#0F0F0F]/95 border dark:border-white/[0.1] text-white text-[10px] sm:text-[11px] font-semibold backdrop-blur-md shadow-soft-md z-20"
        >
          <span className="w-1.5 h-1.5 sm:w-2 sm:h-2 rounded-full bg-[#0D9488] dark:bg-[#00DC82] animate-pulse" />
          <span
            onMouseEnter={() => setActiveBookHover('DSA')}
            onMouseLeave={() => setActiveBookHover(null)}
            className={`transition-colors cursor-pointer ${activeBookHover === 'DSA' ? 'text-sky-400 underline font-bold' : ''}`}
          >
            DSA
          </span>
          <span>•</span>
          <span
            onMouseEnter={() => setActiveBookHover('System Design')}
            onMouseLeave={() => setActiveBookHover(null)}
            className={`transition-colors cursor-pointer ${activeBookHover === 'System Design' ? 'text-teal dark:text-[#00DC82] font-bold underline' : ''}`}
          >
            System Design
          </span>
          <span>•</span>
          <span
            onMouseEnter={() => setActiveBookHover('Projects')}
            onMouseLeave={() => setActiveBookHover(null)}
            className={`transition-colors cursor-pointer ${activeBookHover === 'Projects' ? 'text-amber-400 font-bold underline' : ''}`}
          >
            Projects
          </span>
          <span>•</span>
          <span
            onMouseEnter={() => setActiveBookHover('Behavioral')}
            onMouseLeave={() => setActiveBookHover(null)}
            className={`transition-colors cursor-pointer ${activeBookHover === 'Behavioral' ? 'text-rose-400 font-bold underline' : ''}`}
          >
            Behavioral
          </span>
        </div>
      </div>
    </div>
  );
};
