import React, { useState } from 'react';
import {
  FileText,
  Target,
  Cpu,
  Zap,
  CheckCircle2,
  Radio
} from 'lucide-react';

export interface WorkflowPipelineProps {
  onStartPractice?: () => void;
}

interface PipelineNode {
  id: string;
  title: string;
  category: 'input' | 'core' | 'output';
  badge: string;
  description: string;
  metrics: string;
  tech: string;
}

const PIPELINE_NODES: Record<string, PipelineNode> = {
  resume: {
    id: 'resume',
    title: 'Candidate CV / Resume',
    category: 'input',
    badge: 'STAGE 1 • INGESTION',
    description: 'Deterministic Apache PDFBox & POI tokenization with zero hallucination skill extraction.',
    metrics: '99.4% Extraction Precision',
    tech: 'PDF / DOCX Tokenizer'
  },
  jobTarget: {
    id: 'jobTarget',
    title: 'Target Job Description',
    category: 'input',
    badge: 'STAGE 2 • TARGET ROLE',
    description: 'Semantic vector alignment comparing candidate experience against target role requirements.',
    metrics: 'Cosine Similarity Analysis',
    tech: 'Semantic JD Matcher'
  },
  pgvector: {
    id: 'pgvector',
    title: 'PostgreSQL PGVector Chunks',
    category: 'core',
    badge: 'CORE RETRIEVAL',
    description: 'Isolated pgvector embeddings grounding questions directly in candidate verified background.',
    metrics: '1536-dim Embeddings',
    tech: 'pgvector + Spring AI'
  },
  engine: {
    id: 'engine',
    title: 'PrepPulse AI Engine',
    category: 'core',
    badge: 'CORE INTELLIGENCE',
    description: 'Central intelligence orchestration engine enforcing 60/30/10 question balance and structured evaluation rubrics.',
    metrics: '< 180ms Latency',
    tech: 'Spring Boot + AI Orchestrator'
  },
  dspAudio: {
    id: 'dspAudio',
    title: 'Audio Preparation',
    category: 'input',
    badge: 'VOICE INGESTION',
    description: 'High-fidelity audio streaming and speech transcription with ambient noise suppression.',
    metrics: 'Real-Time Voice Stream',
    tech: 'Web Audio API'
  },
  skillsMastery: {
    id: 'skillsMastery',
    title: '60% Skills Mastery',
    category: 'output',
    badge: 'STAGE 1 OUTPUT',
    description: 'In-depth questions probing core properties, internal mechanisms, and architecture of candidate skills.',
    metrics: '60% Weighted Questions',
    tech: 'Deep-Dive Concept Rubric'
  },
  projectInquiries: {
    id: 'projectInquiries',
    title: '30% Practical Projects',
    category: 'output',
    badge: 'STAGE 2 OUTPUT',
    description: 'Applied scenario questions challenging architectural choices, databases, concurrency, and trade-offs.',
    metrics: '30% Weighted Questions',
    tech: 'System Architecture Rubric'
  },
  coreCsDsa: {
    id: 'coreCsDsa',
    title: '10% DSA & Core CS',
    category: 'output',
    badge: 'STAGE 3 OUTPUT',
    description: 'Foundational computer science questions covering Data Structures, Algorithms, OS, DBMS, and CN.',
    metrics: '10% Weighted Questions',
    tech: 'CS Fundamentals Rubric'
  },
  finalRoadmap: {
    id: 'finalRoadmap',
    title: 'Roadmap & Verifiable PDF',
    category: 'output',
    badge: 'FINAL DELIVERABLE',
    description: 'Comprehensive performance radar with identified knowledge gaps, curated study links, and exportable PDF.',
    metrics: '100% Session Isolation',
    tech: 'iText PDF Engine'
  }
};

export const PrepPulseWorkflowPipeline: React.FC<WorkflowPipelineProps> = () => {
  const [activeNodeId, setActiveNodeId] = useState<string>('engine');
  const activeNode = PIPELINE_NODES[activeNodeId] || PIPELINE_NODES.engine;

  return (
    <div className="relative w-full max-w-6xl mx-auto rounded-3xl p-6 sm:p-10 bg-gradient-to-b from-white via-[#F8FAFC] to-[#F1F5F9] dark:from-[#0A0A0A]/95 dark:to-[#0A0A0A]/95 border-2 border-teal-500/20 dark:border-white/[0.08] shadow-[0_12px_44px_rgba(13,148,136,0.12)] dark:shadow-[0_8px_40px_rgba(0,0,0,0.8)] backdrop-blur-xl transition-all duration-300 overflow-hidden">
      
      {/* Background Dual Atmospheric Glows (Vite Purple + Nuxt Emerald + Nx Cyan) */}
      <div className="absolute -top-32 -left-32 w-96 h-96 bg-purple-500/15 dark:bg-purple-600/15 rounded-full blur-[100px] pointer-events-none" />
      <div className="absolute -bottom-32 -right-32 w-96 h-96 bg-teal-500/20 dark:bg-[#00DC82]/15 rounded-full blur-[100px] pointer-events-none" />
      <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-72 bg-sky-500/15 dark:bg-sky-500/10 rounded-full blur-[120px] pointer-events-none" />

      {/* Header Bar with Live Circuit Indicator & Quick Actions */}
      <div className="relative z-10 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-8 border-b border-teal-200/50 dark:border-white/[0.08]">
        <div className="space-y-1 text-left">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#EBF7F2] dark:bg-[#00DC82]/10 border border-[#D1F0E2] dark:border-[#00DC82]/30 text-[#0D9488] dark:text-[#00DC82] text-xs font-bold tracking-wide">
            <Radio className="w-3.5 h-3.5 animate-pulse text-[#0D9488] dark:text-[#00DC82]" />
            <span>Interactive Architecture Pipeline</span>
          </div>
          <h3 className="text-xl sm:text-2xl font-black text-[#0F172A] dark:text-white tracking-tight">
            How PrepPulse AI Evaluates Candidates Live
          </h3>
          <p className="text-xs sm:text-sm text-[#475569] dark:text-[#A1A1AA]">
            Hover or tap any node to inspect real-time evaluation flow, audio capture, and 60/30/10 scoring.
          </p>
        </div>

        {/* Live Engine Status Indicator (Clean, No Account Redirect) */}
        <div className="flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-teal-50 dark:bg-[#0F0F0F] border border-teal-200 dark:border-white/[0.08] text-xs font-semibold text-mutedSlate dark:text-[#A1A1AA] self-start sm:self-auto shadow-soft-xs">
          <span className="w-2 h-2 rounded-full bg-[#0D9488] dark:bg-[#00DC82] animate-ping" />
          <span className="text-[#0D9488] dark:text-[#00DC82] font-bold">Live AI Active</span>
        </div>
      </div>

      {/* ========================================================================= */}
      {/* VITE-STYLE INTERACTIVE LIVE PIPELINE (Inputs Fan-in -> Core Engine -> Outputs) */}
      {/* ========================================================================= */}
      <div className="relative z-10 py-10 overflow-x-auto select-none">
        <div className="min-w-[820px] flex items-center justify-between gap-6 px-4">
          
          {/* 1. LEFT COLUMN: FAN-IN INPUTS */}
          <div className="w-56 space-y-3 text-left">
            <span className="text-[11px] font-bold uppercase tracking-wider text-[#0D9488] dark:text-[#A1A1AA] block mb-2">
              01 • Raw Inputs
            </span>

            {/* Input Node 1: Resume */}
            <div
              onMouseEnter={() => setActiveNodeId('resume')}
              onClick={() => setActiveNodeId('resume')}
              className={`relative p-3 rounded-2xl border-2 transition-all cursor-pointer flex items-center gap-3 ${
                activeNodeId === 'resume'
                  ? 'bg-emerald-50/70 dark:bg-[#121212] border-[#0D9488] dark:border-[#00DC82] shadow-[0_4px_20px_rgba(13,148,136,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-emerald-300/80 dark:border-white/[0.08] shadow-[0_2px_10px_rgba(16,185,129,0.08)] hover:border-[#0D9488] hover:shadow-[0_4px_16px_rgba(13,148,136,0.18)]'
              }`}
            >
              <div className="w-9 h-9 rounded-xl bg-emerald-50 dark:bg-[#00DC82]/10 border border-emerald-300 dark:border-[#00DC82]/20 flex items-center justify-center text-[#0D9488] dark:text-[#00DC82] shrink-0 shadow-sm">
                <FileText className="w-4.5 h-4.5" />
              </div>
              <div className="min-w-0">
                <p className="text-xs font-bold text-[#0F172A] dark:text-white truncate">CV / Resume Ingestion</p>
                <p className="text-[10px] text-emerald-700 dark:text-[#A1A1AA] font-medium">PDF & DOCX Parser</p>
              </div>
              {/* Output Connection Terminal Pin */}
              <span className="absolute -right-1.5 top-1/2 -translate-y-1/2 w-3 h-3 rounded-full bg-[#0D9488] dark:bg-[#00DC82] border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(13,148,136,0.8)] z-20" />
            </div>

            {/* Input Node 2: Target JD */}
            <div
              onMouseEnter={() => setActiveNodeId('jobTarget')}
              onClick={() => setActiveNodeId('jobTarget')}
              className={`relative p-3 rounded-2xl border-2 transition-all cursor-pointer flex items-center gap-3 ${
                activeNodeId === 'jobTarget'
                  ? 'bg-amber-50/70 dark:bg-[#121212] border-amber-500 dark:border-amber-400 shadow-[0_4px_20px_rgba(245,158,11,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-amber-300/80 dark:border-white/[0.08] shadow-[0_2px_10px_rgba(245,158,11,0.08)] hover:border-amber-500 hover:shadow-[0_4px_16px_rgba(245,158,11,0.18)]'
              }`}
            >
              <div className="w-9 h-9 rounded-xl bg-amber-50 dark:bg-amber-950/40 border border-amber-300 dark:border-amber-800/40 flex items-center justify-center text-amber-600 dark:text-amber-400 shrink-0 shadow-sm">
                <Target className="w-4.5 h-4.5" />
              </div>
              <div className="min-w-0">
                <p className="text-xs font-bold text-[#0F172A] dark:text-white truncate">Target Job Description</p>
                <p className="text-[10px] text-amber-700 dark:text-[#A1A1AA] font-medium">Role & Seniority Match</p>
              </div>
              {/* Output Connection Terminal Pin */}
              <span className="absolute -right-1.5 top-1/2 -translate-y-1/2 w-3 h-3 rounded-full bg-amber-500 dark:bg-amber-400 border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(245,158,11,0.8)] z-20" />
            </div>

            {/* Input Node 3: Audio Stream */}
            <div
              onMouseEnter={() => setActiveNodeId('dspAudio')}
              onClick={() => setActiveNodeId('dspAudio')}
              className={`relative p-3 rounded-2xl border-2 transition-all cursor-pointer flex items-center gap-3 ${
                activeNodeId === 'dspAudio'
                  ? 'bg-purple-50/70 dark:bg-[#121212] border-purple-500 dark:border-purple-400 shadow-[0_4px_20px_rgba(139,92,246,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-purple-300/80 dark:border-white/[0.08] shadow-[0_2px_10px_rgba(139,92,246,0.08)] hover:border-purple-500 hover:shadow-[0_4px_16px_rgba(139,92,246,0.18)]'
              }`}
            >
              <div className="w-9 h-9 rounded-xl bg-purple-50 dark:bg-purple-950/40 border border-purple-300 dark:border-purple-800/40 flex items-center justify-center text-purple-600 dark:text-purple-400 shrink-0 shadow-sm">
                <Cpu className="w-4.5 h-4.5" />
              </div>
              <div className="min-w-0">
                <p className="text-xs font-bold text-[#0F172A] dark:text-white truncate">Audio Preparation</p>
                <p className="text-[10px] text-purple-700 dark:text-[#A1A1AA] font-medium">Voice & Speech Capture</p>
              </div>
              {/* Output Connection Terminal Pin */}
              <span className="absolute -right-1.5 top-1/2 -translate-y-1/2 w-3 h-3 rounded-full bg-purple-500 dark:bg-purple-400 border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(139,92,246,0.8)] z-20" />
            </div>
          </div>

          {/* 2. CENTER: THE ENGINE HUB & CONNECTING FIBERS (Exact Vite Style) */}
          <div className="relative flex-1 flex flex-col items-center justify-center px-0">
            
            {/* SVG Connecting Curves with Animated Glowing Data Particles */}
            <svg
              className="absolute top-0 -left-6 -right-6 bottom-0 w-[calc(100%+48px)] h-full pointer-events-none overflow-visible"
              viewBox="0 0 400 240"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
            >
              {/* Static Guide Tracks from the 3 Left Inputs */}
              <path
                d="M 0 50 C 75 50, 95 120, 152 120"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />
              <path
                d="M 0 120 L 152 120"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />
              <path
                d="M 0 190 C 75 190, 95 120, 152 120"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />

              {/* Animated Glowing Laser Pulses Traveling Inward FROM the 3 Left Inputs directly into AI Engine */}
              <path
                d="M 0 50 C 75 50, 95 120, 152 120"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_2.4s_linear_infinite] stroke-[#059669] dark:stroke-[#00DC82]"
              />
              <path
                d="M 0 120 L 152 120"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_2.0s_linear_infinite] stroke-[#D97706] dark:stroke-[#38BDF8]"
              />
              <path
                d="M 0 190 C 75 190, 95 120, 152 120"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_2.8s_linear_infinite] stroke-[#7C3AED] dark:stroke-[#A78BFA]"
              />

              {/* Static Guide Tracks from AI Engine to the 4 Right Outputs */}
              <path
                d="M 248 120 C 300 120, 330 35, 400 35"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />
              <path
                d="M 248 120 C 300 120, 330 90, 400 90"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />
              <path
                d="M 248 120 C 300 120, 330 145, 400 145"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />
              <path
                d="M 248 120 C 300 120, 330 200, 400 200"
                stroke="currentColor"
                className="text-slate-300 dark:text-white/10"
                strokeWidth="2.5"
              />

              {/* Animated Glowing Laser Pulses Traveling Outward to the 4 Outputs */}
              <path
                d="M 248 120 C 300 120, 330 35, 400 35"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_2.2s_linear_infinite] stroke-[#059669] dark:stroke-[#00DC82]"
              />
              <path
                d="M 248 120 C 300 120, 330 90, 400 90"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_2.6s_linear_infinite] stroke-[#7C3AED] dark:stroke-[#A78BFA]"
              />
              <path
                d="M 248 120 C 300 120, 330 145, 400 145"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_2.4s_linear_infinite] stroke-[#0284C7] dark:stroke-[#38BDF8]"
              />
              <path
                d="M 248 120 C 300 120, 330 200, 400 200"
                strokeWidth="3.5"
                strokeDasharray="20 120"
                className="animate-[dash_1.9s_linear_infinite] stroke-[#0D9488] dark:stroke-[#00DC82]"
              />
            </svg>

            {/* Central 3D Engine Hub (Exact Vite Squircle with Glowing Core) */}
            <div
              onMouseEnter={() => setActiveNodeId('engine')}
              onClick={() => setActiveNodeId('engine')}
              className={`relative z-10 w-24 h-24 sm:w-28 sm:h-28 rounded-3xl bg-gradient-to-b from-white via-teal-50/40 to-emerald-50/30 dark:from-[#0A0A0A] dark:to-[#0A0A0A] border-2 transition-all duration-300 flex flex-col items-center justify-center p-3 cursor-pointer shadow-[0_12px_36px_rgba(13,148,136,0.22)] dark:shadow-soft-xl hover:scale-105 ${
                activeNodeId === 'engine'
                  ? 'border-[#0D9488] dark:border-[#00DC82] shadow-teal-glow dark:shadow-[0_0_35px_rgba(0,220,130,0.45)] ring-4 ring-teal/20 dark:ring-[#00DC82]/20'
                  : 'border-teal-400/40 dark:border-white/[0.12] hover:border-[#0D9488]/70 dark:hover:border-[#00DC82]/60'
              }`}
            >
              {/* Outer Glowing Ring */}
              <div className="absolute -inset-1.5 rounded-3xl bg-gradient-to-tr from-[#0D9488] via-purple-500 to-[#00DC82] opacity-35 dark:opacity-40 blur-md pointer-events-none animate-pulse" />

              {/* PrepPulse Lightning Core Icon */}
              <div className="w-12 h-12 rounded-2xl bg-gradient-to-tr from-[#0D9488] via-[#059669] to-[#14B8A6] dark:from-[#00DC82] dark:to-[#10B981] flex items-center justify-center text-white dark:text-[#000000] font-black text-2xl shadow-[0_4px_16px_rgba(13,148,136,0.35)] relative">
                <span>P</span>
                <Zap className="w-4 h-4 text-amber-300 dark:text-amber-400 absolute -top-1 -right-1 fill-current animate-bounce" />
              </div>

              <span className="text-[10px] font-extrabold uppercase tracking-wider text-[#0F172A] dark:text-white mt-1.5">
                AI Engine
              </span>
            </div>
          </div>

          {/* 3. RIGHT COLUMN: SEQUENTIAL GROUNDED OUTPUTS */}
          <div className="w-64 space-y-2.5 text-left">
            <span className="text-[11px] font-bold uppercase tracking-wider text-[#0D9488] dark:text-[#A1A1AA] block mb-2">
              02 • Grounded Evaluation Pipeline
            </span>

            {/* Output Node 1: 60% Skills Mastery */}
            <div
              onMouseEnter={() => setActiveNodeId('skillsMastery')}
              onClick={() => setActiveNodeId('skillsMastery')}
              className={`relative p-2.5 rounded-2xl border-2 transition-all cursor-pointer flex items-center justify-between gap-3 ${
                activeNodeId === 'skillsMastery'
                  ? 'bg-emerald-50/70 dark:bg-[#121212] border-[#0D9488] dark:border-[#00DC82] shadow-[0_4px_16px_rgba(13,148,136,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-emerald-300/80 dark:border-white/[0.08] shadow-sm hover:border-emerald-500'
              }`}
            >
              {/* Input Connection Terminal Pin */}
              <span className="absolute -left-1 top-1/2 -translate-y-1/2 w-2.5 h-2.5 rounded-full bg-[#0D9488] dark:bg-[#00DC82] border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(0,220,130,0.8)] z-20" />
              <div className="flex items-center gap-2.5 min-w-0">
                <span className="w-2 h-2 rounded-full bg-[#0D9488] dark:bg-[#00DC82] shrink-0" />
                <span className="text-xs font-bold text-[#0F172A] dark:text-white truncate">60% Skills Mastery</span>
              </div>
              <span className="text-[10px] font-black text-emerald-800 dark:text-[#00DC82] bg-emerald-100 dark:bg-[#00DC82]/10 border border-emerald-300 dark:border-transparent px-2 py-0.5 rounded-full">
                Core
              </span>
            </div>

            {/* Output Node 2: 30% Projects */}
            <div
              onMouseEnter={() => setActiveNodeId('projectInquiries')}
              onClick={() => setActiveNodeId('projectInquiries')}
              className={`relative p-2.5 rounded-2xl border-2 transition-all cursor-pointer flex items-center justify-between gap-3 ${
                activeNodeId === 'projectInquiries'
                  ? 'bg-purple-50/70 dark:bg-[#121212] border-purple-500 dark:border-purple-400 shadow-[0_4px_16px_rgba(139,92,246,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-purple-300/80 dark:border-white/[0.08] shadow-sm hover:border-purple-500'
              }`}
            >
              {/* Input Connection Terminal Pin */}
              <span className="absolute -left-1 top-1/2 -translate-y-1/2 w-2.5 h-2.5 rounded-full bg-purple-500 dark:bg-purple-400 border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(139,92,246,0.8)] z-20" />
              <div className="flex items-center gap-2.5 min-w-0">
                <span className="w-2 h-2 rounded-full bg-purple-500 dark:bg-purple-400 shrink-0" />
                <span className="text-xs font-bold text-[#0F172A] dark:text-white truncate">30% Project Inquiries</span>
              </div>
              <span className="text-[10px] font-black text-purple-800 dark:text-purple-300 bg-purple-100 dark:bg-purple-950/40 border border-purple-300 dark:border-transparent px-2 py-0.5 rounded-full">
                Applied
              </span>
            </div>

            {/* Output Node 3: 10% DSA & Core CS */}
            <div
              onMouseEnter={() => setActiveNodeId('coreCsDsa')}
              onClick={() => setActiveNodeId('coreCsDsa')}
              className={`relative p-2.5 rounded-2xl border-2 transition-all cursor-pointer flex items-center justify-between gap-3 ${
                activeNodeId === 'coreCsDsa'
                  ? 'bg-sky-50/70 dark:bg-[#121212] border-sky-500 dark:border-sky-400 shadow-[0_4px_16px_rgba(56,189,248,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-sky-300/80 dark:border-white/[0.08] shadow-sm hover:border-sky-500'
              }`}
            >
              {/* Input Connection Terminal Pin */}
              <span className="absolute -left-1 top-1/2 -translate-y-1/2 w-2.5 h-2.5 rounded-full bg-sky-500 dark:bg-sky-400 border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(56,189,248,0.8)] z-20" />
              <div className="flex items-center gap-2.5 min-w-0">
                <span className="w-2 h-2 rounded-full bg-sky-500 dark:bg-sky-400 shrink-0" />
                <span className="text-xs font-bold text-[#0F172A] dark:text-white truncate">10% DSA & Core CS</span>
              </div>
              <span className="text-[10px] font-black text-sky-800 dark:text-sky-300 bg-sky-100 dark:bg-sky-950/40 border border-sky-300 dark:border-transparent px-2 py-0.5 rounded-full">
                OS/DBMS
              </span>
            </div>

            {/* Output Node 4: Verifiable PDF Roadmap */}
            <div
              onMouseEnter={() => setActiveNodeId('finalRoadmap')}
              onClick={() => setActiveNodeId('finalRoadmap')}
              className={`relative p-2.5 rounded-2xl border-2 transition-all cursor-pointer flex items-center justify-between gap-3 ${
                activeNodeId === 'finalRoadmap'
                  ? 'bg-emerald-50/70 dark:bg-[#121212] border-emerald-500 dark:border-[#00DC82] shadow-[0_4px_16px_rgba(13,148,136,0.22)] scale-[1.02]'
                  : 'bg-white dark:bg-[#0F0F0F]/80 border-teal-300/80 dark:border-white/[0.08] shadow-sm hover:border-emerald-400/40 dark:hover:border-white/[0.2]'
              }`}
            >
              {/* Input Connection Terminal Pin */}
              <span className="absolute -left-1 top-1/2 -translate-y-1/2 w-2.5 h-2.5 rounded-full bg-emerald-500 dark:bg-[#00DC82] border-2 border-white dark:border-[#0A0A0A] shadow-[0_0_8px_rgba(0,220,130,0.8)] z-20" />
              <div className="flex items-center gap-2.5 min-w-0">
                <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 dark:text-[#00DC82] shrink-0" />
                <span className="text-xs font-bold text-[#0F172A] dark:text-white truncate">Verifiable PDF Roadmap</span>
              </div>
              <span className="text-[10px] font-black text-emerald-800 dark:text-[#00DC82] bg-emerald-100 dark:bg-[#00DC82]/10 border border-emerald-300 dark:border-transparent px-2 py-0.5 rounded-full">
                Export
              </span>
            </div>
          </div>

        </div>
      </div>

      {/* ========================================================================= */}
      {/* REAL-TIME ARCHITECTURE INSPECTOR CARD (Bottom Dock)                        */}
      {/* ========================================================================= */}
      <div className="relative z-10 mt-4 p-4 sm:p-5 rounded-2xl bg-white dark:bg-[#0F0F0F] border-2 border-teal-200/80 dark:border-white/[0.08] text-left flex flex-col md:flex-row md:items-center md:justify-between gap-4 shadow-[0_6px_24px_rgba(13,148,136,0.08)]">
        <div className="space-y-1">
          <div className="flex items-center gap-2">
            <span className="text-[10px] font-bold uppercase tracking-wider text-[#0D9488] dark:text-[#00DC82] bg-teal-50 dark:bg-[#00DC82]/10 border border-teal-200 dark:border-[#00DC82]/20 px-2.5 py-0.5 rounded-md">
              {activeNode.badge}
            </span>
            <h4 className="text-sm sm:text-base font-extrabold text-[#0F172A] dark:text-white">
              {activeNode.title}
            </h4>
          </div>
          <p className="text-xs text-[#475569] dark:text-[#A1A1AA] max-w-2xl leading-relaxed">
            {activeNode.description}
          </p>
        </div>

        <div className="flex items-center gap-4 shrink-0 border-t md:border-t-0 md:border-l border-teal-200/60 dark:border-white/[0.08] pt-2 md:pt-0 md:pl-5">
          <div className="text-left md:text-right">
            <span className="block text-[10px] font-semibold text-mutedSlate dark:text-[#A1A1AA] uppercase tracking-wider">
              Benchmark
            </span>
            <span className="text-xs sm:text-sm font-black text-[#0D9488] dark:text-[#00DC82]">
              {activeNode.metrics}
            </span>
          </div>

          <div className="text-left md:text-right">
            <span className="block text-[10px] font-semibold text-mutedSlate dark:text-[#A1A1AA] uppercase tracking-wider">
              Component
            </span>
            <span className="text-xs sm:text-sm font-bold text-[#0F172A] dark:text-white">
              {activeNode.tech}
            </span>
          </div>
        </div>
      </div>

    </div>
  );
};
