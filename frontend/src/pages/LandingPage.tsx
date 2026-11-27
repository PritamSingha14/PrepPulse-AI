import React from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Sparkles,
  Shield,
  Clock,
  Lock,
  Volume2,
  Target,
  Check,
  Star,
  FileText,
  Users,
  BarChart3,
  Code2,
  Send
} from 'lucide-react';
import { Button } from '../components/common/Button';
import { Navbar } from '../components/layout/Navbar';
import { Footer } from '../components/layout/Footer';
import { Hero3DScene } from '../components/3d/Hero3DScene';
import { PrepPulseWorkflowPipeline } from '../components/home/PrepPulseWorkflowPipeline';
import { authService } from '../services/auth-service';

export const LandingPage: React.FC = () => {
  const navigate = useNavigate();
  const currentUser = authService.getCurrentUser();

  const handleStart = (mode?: string) => {
    const targetUrl = mode ? `/resume-upload?mode=${mode}` : '/resume-upload';
    if (currentUser) {
      navigate(targetUrl);
    } else {
      navigate(`/auth?redirect=${encodeURIComponent(targetUrl)}`);
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#FAF8F5] dark:bg-[#000000] text-charcoal dark:text-white transition-colors duration-200">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:px-4 focus:py-2 focus:bg-teal dark:focus:bg-[#00DC82] focus:text-white dark:focus:text-[#000000] focus:rounded-btn focus:font-semibold focus:shadow-teal-glow focus:outline-none"
      >
        Skip to main content
      </a>
      <Navbar user={currentUser} onLogout={() => window.location.reload()} />

      <main id="main-content" tabIndex={-1} className="flex-1 outline-none">
        
        {/* ========================================================================= */}
        {/* HERO SECTION — NUXT.COM PURE BLACK VOID + UPPER EMERALD GLOW               */}
        {/* ========================================================================= */}
        <section className="relative overflow-hidden pt-8 pb-10 md:pt-12 md:pb-14 bg-[#FAF8F5] dark:bg-[#000000] transition-colors">
          {/* Nuxt-Style Ethereal Emerald Atmospheric Radial Glow (Upper Green mixing down into Pure Pitch Black) */}
          <div className="absolute top-0 left-1/2 -translate-x-1/2 w-full max-w-[1600px] h-[650px] pointer-events-none z-0 overflow-hidden dark:block hidden">
            <div
              className="w-full h-full"
              style={{
                background: 'radial-gradient(ellipse 85% 65% at 50% -10%, rgba(0, 220, 130, 0.35) 0%, rgba(0, 220, 130, 0.16) 42%, rgba(0, 0, 0, 0.85) 75%, #000000 100%)',
              }}
            />
          </div>
          {/* Light-theme upper atmospheric glow: Mint & Emerald-Teal mixing into porcelain white */}
          <div className="absolute top-0 left-1/2 -translate-x-1/2 w-full max-w-[1600px] h-[680px] pointer-events-none z-0 overflow-hidden dark:hidden block">
            <div
              className="w-full h-full"
              style={{
                background: 'radial-gradient(ellipse 85% 65% at 50% -12%, rgba(13, 148, 136, 0.28) 0%, rgba(16, 185, 129, 0.16) 38%, rgba(250, 248, 245, 0.85) 72%, #FAF8F5 100%)',
              }}
            />
          </div>

          <div className="max-w-[1380px] mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-10 xl:gap-12 items-center">
              
              {/* Left Column: Headline, Description & Calls to Action */}
              <div className="lg:col-span-5 space-y-6 sm:space-y-7 text-left animate-fade-in-up">
                {/* Small Pill Badge: AI-Powered Interview Preparation */}
                <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-[#FFF5EB] dark:bg-[#00DC82]/10 border border-[#FDE68A] dark:border-[#00DC82]/30 text-[#B45309] dark:text-[#00DC82] text-xs sm:text-sm font-semibold tracking-wide shadow-soft-xs">
                  <Sparkles className="w-4 h-4 text-[#D97706] dark:text-[#00DC82] animate-spin" style={{ animationDuration: '6s' }} />
                  <span>AI-Powered Interview Preparation</span>
                </div>

                {/* Main Heading: "Walk Into Your Next Interview With Confidence." */}
                <h1 className="text-4xl sm:text-5xl lg:text-[52px] xl:text-[58px] font-extrabold text-[#0F172A] dark:text-white tracking-tight leading-[1.12]">
                  Walk Into Your Next <br className="hidden sm:inline" />
                  Interview <br className="hidden sm:inline" />
                  With <span className="relative inline-block text-[#0D9488] dark:text-transparent dark:bg-clip-text dark:bg-gradient-to-r dark:from-[#00DC82] dark:via-[#10B981] dark:to-[#00DC82] dark:drop-shadow-[0_0_24px_rgba(0,220,130,0.45)]">
                    Confidence.
                    {/* Hand-drawn curved green brush stroke underline */}
                    <svg
                      className="absolute -bottom-2 left-0 w-full h-3.5 text-[#0D9488] dark:text-[#00DC82] dark:drop-shadow-[0_0_8px_rgba(0,220,130,0.6)] overflow-visible"
                      viewBox="0 0 240 12"
                      fill="none"
                      xmlns="http://www.w3.org/2000/svg"
                    >
                      <path
                        d="M3 8.5C55 3.5 125 2.5 237 9.5"
                        stroke="currentColor"
                        strokeWidth="4"
                        strokeLinecap="round"
                      />
                    </svg>
                  </span>
                </h1>

                {/* Supporting description */}
                <p className="text-base sm:text-lg text-[#475569] dark:text-[#A1A1AA] leading-[1.65] max-w-xl font-normal">
                  A realistic, AI-driven interview platform that prepares you with resume-based questions, expert evaluation, and personalized improvement plans.
                </p>

                {/* Primary & Secondary CTA Buttons */}
                <div className="pt-1 flex flex-col sm:flex-row items-stretch sm:items-center gap-3.5">
                  <Button
                    size="lg"
                    variant="primary"
                    onClick={() => handleStart()}
                    rightIcon={<ArrowRight className="w-4.5 h-4.5" />}
                    className="rounded-full bg-[#0D9488] hover:bg-[#0F766E] dark:bg-[#00DC82] dark:hover:bg-[#10B981] text-white dark:text-[#000000] shadow-teal-glow dark:shadow-[0_0_24px_rgba(0,220,130,0.4)] text-[15px] sm:text-[16px] font-bold px-7 py-3.5 transition-all hover:scale-105 active:scale-95 cursor-pointer"
                  >
                    Start Practising Now
                  </Button>

                  <a href="#how-it-works">
                    <Button
                      size="lg"
                      variant="outline"
                      className="w-full sm:w-auto rounded-full border-[#E2E8F0] dark:border-white/[0.12] bg-white dark:bg-white/[0.04] text-[#0F172A] dark:text-white text-[15px] sm:text-[16px] font-semibold px-6 py-3.5 transition-all hover:bg-surface-subtle dark:hover:bg-white/[0.08] hover:scale-105 cursor-pointer shadow-soft-xs"
                    >
                      Explore How It Works
                    </Button>
                  </a>
                </div>

                {/* Three feature indicators matching reference Images 1 & 2 */}
                <div className="pt-4 sm:pt-6 space-y-3">
                  {/* Row 1: Resume-Based Questions & Realistic Mock Interviews */}
                  <div className="flex flex-wrap items-center gap-x-6 sm:gap-x-8 gap-y-3">
                    {/* Feature 1 */}
                    <div className="flex items-center gap-2.5 shrink-0">
                      <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-[#EBF7F2] dark:bg-[#00DC82]/10 border border-[#CEEAD6] dark:border-[#00DC82]/25 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shadow-soft-xs transition-transform hover:scale-105">
                        <FileText className="w-5 h-5 text-[#0D9488] dark:text-[#00DC82]" />
                      </div>
                      <span className="text-[#334155] dark:text-[#A1A1AA] text-[14px] sm:text-[15px] whitespace-nowrap">
                        <strong className="text-[#0F172A] dark:text-white font-bold mr-1.5">Resume-Based</strong>
                        Questions
                      </span>
                    </div>

                    {/* Feature 2 */}
                    <div className="flex items-center gap-2.5 shrink-0">
                      <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-[#EBF7F2] dark:bg-[#00DC82]/10 border border-[#CEEAD6] dark:border-[#00DC82]/25 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shadow-soft-xs transition-transform hover:scale-105">
                        <Target className="w-5 h-5 text-[#0D9488] dark:text-[#00DC82]" />
                      </div>
                      <span className="text-[#334155] dark:text-[#A1A1AA] text-[14px] sm:text-[15px] whitespace-nowrap">
                        <strong className="text-[#0F172A] dark:text-white font-bold mr-1.5">Realistic</strong>
                        Mock Interviews
                      </span>
                    </div>
                  </div>

                  {/* Row 2: Actionable Feedback */}
                  <div className="flex items-center gap-2.5 shrink-0">
                    <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-[#EBF7F2] dark:bg-[#00DC82]/10 border border-[#CEEAD6] dark:border-[#00DC82]/25 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shadow-soft-xs transition-transform hover:scale-105">
                      <BarChart3 className="w-5 h-5 text-[#0D9488] dark:text-[#00DC82]" />
                    </div>
                    <span className="text-[#334155] dark:text-[#A1A1AA] text-[14px] sm:text-[15px] whitespace-nowrap">
                      <strong className="text-[#0F172A] dark:text-white font-bold mr-1.5">Actionable</strong>
                      Feedback
                    </span>
                  </div>
                </div>
              </div>

              {/* Right Column: Expanded, Grand 3D Illustrated Interview Scene */}
              <div className="lg:col-span-7 flex justify-center lg:justify-end">
                <Hero3DScene onStartPractice={() => handleStart()} />
              </div>

            </div>
          </div>
        </section>

        {/* ========================================================================= */}
        {/* ORGANIC CURVED SECTION DIVIDER                                            */}
        {/* ========================================================================= */}
        <div className="w-full overflow-hidden leading-none bg-[#F2F7F4] dark:bg-[#000000]">
          <svg
            className="relative block w-full h-8 sm:h-14 text-white dark:text-[#000000]"
            viewBox="0 0 1200 120"
            preserveAspectRatio="none"
            fill="currentColor"
          >
            <path d="M0,0 C180,85 360,-35 560,50 C760,135 980,15 1200,35 L1200,120 L0,120 Z" />
          </svg>
        </div>

        {/* ========================================================================= */}
        {/* VITE-STYLE INTERACTIVE LIVE WORKFLOW PIPELINE                             */}
        {/* ========================================================================= */}
        <section className="py-14 sm:py-20 bg-white dark:bg-[#000000] border-b border-[#E8E5DF] dark:border-white/[0.08] relative transition-colors">
          <div className="max-w-[1380px] mx-auto px-4 sm:px-6 lg:px-8 text-center space-y-5">
            <div className="inline-flex items-center gap-2 px-3.5 py-1 rounded-full bg-teal-light/70 dark:bg-[#00DC82]/10 border border-teal/20 dark:border-[#00DC82]/30 text-[#0D9488] dark:text-[#00DC82] text-xs font-semibold">
              <Sparkles className="w-3.5 h-3.5 text-[#0D9488] dark:text-[#00DC82]" />
              <span>Interactive Architecture Pipeline</span>
            </div>
            <h2 className="text-3xl sm:text-4xl lg:text-[44px] font-extrabold text-[#0F172A] dark:text-white tracking-tight">
              End-to-End Interview Intelligence Flow
            </h2>
            <p className="text-base sm:text-[17px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed max-w-2xl mx-auto font-normal">
              Live visualization of candidate CV ingestion, isolated PGVector retrieval, 60/30/10 balanced question generation, and verified rubrics.
            </p>

            <div className="pt-6 sm:pt-8">
              <PrepPulseWorkflowPipeline onStartPractice={() => handleStart()} />
            </div>
          </div>
        </section>

        {/* ========================================================================= */}
        {/* THREE PRACTICE MODES SECTION                                              */}
        {/* ========================================================================= */}
        <div id="practice-modes" className="scroll-mt-24" />
        <section id="modes" className="py-16 md:py-24 bg-white dark:bg-[#000000] border-b border-[#E8E5DF] dark:border-white/[0.08] scroll-mt-24 transition-colors">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-center space-y-12">
            
            {/* Header with Focused Preparation Badge & Decorative Sparks */}
            <div className="max-w-3xl mx-auto space-y-3.5">
              <div className="inline-flex items-center gap-1.5 px-3.5 py-1 rounded-full bg-teal-light/70 dark:bg-[#00DC82]/10 border border-teal/20 dark:border-[#00DC82]/30 text-[#0D9488] dark:text-[#00DC82] text-xs font-semibold">
                <Target className="w-3.5 h-3.5" />
                <span>Focused Preparation</span>
              </div>

              <div className="flex items-center justify-center gap-3">
                <span className="text-[#0D9488] dark:text-[#00DC82] font-bold text-lg hidden sm:inline">\ /</span>
                <h2 className="text-3xl sm:text-4xl font-extrabold text-[#0F172A] dark:text-white tracking-tight">
                  Three Practice Modes Built for Every Stage
                </h2>
                <span className="text-[#0D9488] dark:text-[#00DC82] font-bold text-lg hidden sm:inline">\ /</span>
              </div>

              <p className="text-base sm:text-[17px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed max-w-2xl mx-auto font-normal">
                Choose the mode tailored to what you need—from quick knowledge checks to realistic conversational mock rounds.
              </p>
            </div>

            {/* 3 Horizontally Aligned Practice Mode Cards */}
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6 sm:gap-8 text-left">
              
              {/* Card 1: Voice Mock Interview */}
              <div
                onClick={() => handleStart('VOICE')}
                className="group relative rounded-3xl p-6 sm:p-7 border border-[#E8E5DF] dark:border-white/[0.08] bg-[#FAF8F5]/60 dark:bg-[#0A0A0A] shadow-soft-md hover:shadow-teal-glow dark:shadow-[0_4px_24px_rgba(0,0,0,0.6)] dark:hover:border-[#00DC82]/40 dark:hover:shadow-[0_0_30px_rgba(0,220,130,0.15)] transition-all duration-300 hover:-translate-y-1.5 cursor-pointer flex flex-col justify-between"
              >
                <div className="space-y-4">
                  <div className="flex items-center justify-between">
                    {/* Exact 3D Microphone Icon */}
                    <div className="w-16 h-16 rounded-2xl bg-teal-50 dark:bg-[#00DC82]/10 p-2 flex items-center justify-center group-hover:scale-110 transition-transform duration-300 shadow-soft-xs">
                      <img
                        src="/images/3d-mic-exact.png"
                        alt="3D Microphone"
                        className="w-full h-full object-contain animate-float-3d"
                      />
                    </div>

                    {/* Badge: Speech Ready */}
                    <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-50 dark:bg-[#00DC82]/10 border border-emerald-200/80 dark:border-[#00DC82]/30 text-emerald-700 dark:text-[#00DC82] text-xs font-semibold">
                      <Volume2 className="w-3.5 h-3.5 text-emerald-600 dark:text-[#00DC82] animate-pulse" />
                      <span>Speech Ready</span>
                    </span>
                  </div>

                  <div className="space-y-2">
                    <h3 className="text-xl sm:text-[22px] font-bold text-[#0F172A] dark:text-white group-hover:text-teal dark:group-hover:text-[#00DC82] transition-colors">
                      Voice Mock Interview
                    </h3>
                    <p className="text-sm sm:text-[15px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                      Practise answering questions based on your resume, projects, skills, and target role through realistic voice interviews.
                    </p>
                  </div>

                  {/* Feature Checklist */}
                  <ul className="space-y-2 pt-2 text-xs sm:text-[13px] text-[#0F172A] dark:text-slate-200 font-medium">
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-[#0D9488] dark:text-[#00DC82] shrink-0" />
                      <span>Real-time audio transcription</span>
                    </li>
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-[#0D9488] dark:text-[#00DC82] shrink-0" />
                      <span>Deep-dive project follow-ups</span>
                    </li>
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-[#0D9488] dark:text-[#00DC82] shrink-0" />
                      <span>Behavioral & STAR rubric scoring</span>
                    </li>
                  </ul>
                </div>

                {/* Bottom Action Button */}
                <div className="pt-6">
                  <Button
                    variant="primary"
                    size="md"
                    className="w-full justify-between rounded-full bg-[#0D9488] hover:bg-[#0F766E] dark:bg-[#00DC82] dark:hover:bg-[#10B981] text-white dark:text-[#000000] shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)] text-[14px] sm:text-[15px] font-bold py-2.5 transition-all"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleStart('VOICE');
                    }}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                  >
                    Start Voice Session
                  </Button>
                </div>
              </div>

              {/* Card 2: MCQ Assessment */}
              <div
                onClick={() => handleStart('MCQ')}
                className="group relative rounded-3xl p-6 sm:p-7 border border-[#E8E5DF] dark:border-white/[0.08] bg-[#FAF8F5]/60 dark:bg-[#0A0A0A] shadow-soft-md hover:shadow-soft-lg dark:shadow-[0_4px_24px_rgba(0,0,0,0.6)] dark:hover:border-amber-500/40 dark:hover:shadow-[0_0_30px_rgba(245,158,11,0.15)] transition-all duration-300 hover:-translate-y-1.5 cursor-pointer flex flex-col justify-between"
              >
                <div className="space-y-4">
                  <div className="flex items-center justify-between">
                    {/* Exact 3D Checklist Icon */}
                    <div className="w-16 h-16 rounded-2xl bg-amber-50 dark:bg-amber-950/40 p-2 flex items-center justify-center group-hover:scale-110 transition-transform duration-300 shadow-soft-xs">
                      <img
                        src="/images/3d-checklist-exact.png"
                        alt="3D Checklist"
                        className="w-full h-full object-contain animate-float-3d"
                        style={{ animationDelay: '1s' }}
                      />
                    </div>

                    {/* Badge: Timed Diagnostic */}
                    <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-amber-50 dark:bg-amber-950/40 border border-amber-200/80 dark:border-amber-700/40 text-amber-700 dark:text-amber-300 text-xs font-semibold">
                      <Clock className="w-3.5 h-3.5 text-amber-600 dark:text-amber-400" />
                      <span>Timed Diagnostic</span>
                    </span>
                  </div>

                  <div className="space-y-2">
                    <h3 className="text-xl sm:text-[22px] font-bold text-[#0F172A] dark:text-white group-hover:text-amber-600 dark:group-hover:text-amber-400 transition-colors">
                      MCQ Assessment
                    </h3>
                    <p className="text-sm sm:text-[15px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                      Assess your knowledge across technical concepts, tools, and skills relevant to your experience and target role.
                    </p>
                  </div>

                  {/* Feature Checklist */}
                  <ul className="space-y-2 pt-2 text-xs sm:text-[13px] text-[#0F172A] dark:text-slate-200 font-medium">
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-[#D97706] shrink-0" />
                      <span>Reliable, server-side scoring</span>
                    </li>
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-[#D97706] shrink-0" />
                      <span>Timed questions with easy navigation</span>
                    </li>
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-[#D97706] shrink-0" />
                      <span>Clear explanations to strengthen understanding</span>
                    </li>
                  </ul>
                </div>

                {/* Bottom Action Button */}
                <div className="pt-6">
                  <Button
                    variant="outline"
                    size="md"
                    className="w-full justify-between rounded-full border-[#E8E5DF] dark:border-white/[0.12] bg-white dark:bg-white/[0.04] text-[#0F172A] dark:text-white group-hover:border-[#0D9488] group-hover:dark:border-[#00DC82] group-hover:text-[#0D9488] group-hover:dark:text-[#00DC82] text-[14px] sm:text-[15px] font-semibold py-2.5 transition-all"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleStart('MCQ');
                    }}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                  >
                    Start MCQ Assessment
                  </Button>
                </div>
              </div>

              {/* Card 3: Combined Practice */}
              <div
                onClick={() => handleStart('COMBINED')}
                className="group relative rounded-3xl p-6 sm:p-7 border border-purple-200/70 dark:border-purple-800/40 bg-[#FAF8F5]/60 dark:bg-[#0A0A0A] shadow-soft-md hover:shadow-teal-glow dark:shadow-[0_4px_24px_rgba(0,0,0,0.6)] dark:hover:border-purple-500/40 dark:hover:shadow-[0_0_30px_rgba(139,92,246,0.15)] transition-all duration-300 hover:-translate-y-1.5 cursor-pointer flex flex-col justify-between"
              >
                <div className="space-y-4">
                  <div className="flex items-center justify-between">
                    {/* Exact 3D Stacked Layers Icon */}
                    <div className="w-16 h-16 rounded-2xl bg-purple-50 dark:bg-purple-950/40 p-2 flex items-center justify-center group-hover:scale-110 transition-transform duration-300 shadow-soft-xs">
                      <img
                        src="/images/3d-layers-exact.png"
                        alt="3D Stacked Layers"
                        className="w-full h-full object-contain animate-float-3d"
                        style={{ animationDelay: '2s' }}
                      />
                    </div>

                    {/* Badge: Recommended */}
                    <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-purple-50 dark:bg-purple-950/40 border border-purple-200/80 dark:border-purple-700/40 text-purple-700 dark:text-purple-300 text-xs font-semibold">
                      <Star className="w-3.5 h-3.5 fill-purple-500 text-purple-500" />
                      <span>Recommended</span>
                    </span>
                  </div>

                  <div className="space-y-2">
                    <h3 className="text-xl sm:text-[22px] font-bold text-[#0F172A] dark:text-white group-hover:text-purple-600 dark:group-hover:text-purple-400 transition-colors">
                      Combined Practice
                    </h3>
                    <p className="text-sm sm:text-[15px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                      A complete preparation session combining objective assessments and an adaptive mock interview with focused feedback.
                    </p>
                  </div>

                  {/* Feature Checklist */}
                  <ul className="space-y-2 pt-2 text-xs sm:text-[13px] text-[#0F172A] dark:text-slate-200 font-medium">
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-purple-600 shrink-0" />
                      <span>Stage 1 MCQ + Stage 2 Voice</span>
                    </li>
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-purple-600 shrink-0" />
                      <span>Adaptive question bridging</span>
                    </li>
                    <li className="flex items-center gap-2">
                      <Check className="w-4 h-4 text-purple-600 shrink-0" />
                      <span>Unified weighted skill report</span>
                    </li>
                  </ul>
                </div>

                {/* Bottom Action Button */}
                <div className="pt-6">
                  <Button
                    variant="outline"
                    size="md"
                    className="w-full justify-between rounded-full border-purple-200 dark:border-purple-800 bg-purple-50/50 dark:bg-purple-950/30 text-purple-700 dark:text-purple-300 group-hover:bg-[#8B5CF6] group-hover:text-white group-hover:border-[#8B5CF6] text-[14px] sm:text-[15px] font-semibold py-2.5 transition-all"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleStart('COMBINED');
                    }}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                  >
                    Start Combined Round
                  </Button>
                </div>
              </div>

            </div>
          </div>
        </section>

        {/* ========================================================================= */}
        {/* HOW IT WORKS SECTION (Simple 4-Step Sequence with Timeline & Plane)       */}
        {/* ========================================================================= */}
        <section id="how-it-works" className="py-20 bg-[#FAF8F5] dark:bg-[#000000] border-b border-[#E8E5DF] dark:border-white/[0.08] scroll-mt-24 transition-colors">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-12">
            
            {/* Header with 4-Step Badge */}
            <div className="text-center max-w-2xl mx-auto space-y-3 relative">
              <div className="inline-flex items-center gap-1.5 px-3.5 py-1 rounded-full bg-surface-subtle dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] text-xs sm:text-[13px] font-semibold text-[#0F172A] dark:text-white">
                <span>Simple 4-Step Sequence</span>
              </div>
              <h2 className="text-3xl sm:text-4xl font-extrabold text-[#0F172A] dark:text-white tracking-tight">
                How PrepPulse Works
              </h2>
              <p className="text-base sm:text-[17px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                No complex setup. We ground every question in your actual professional background.
              </p>

              {/* Decorative Origami Paper Airplane */}
              <div className="hidden lg:block absolute -top-4 -right-16 text-[#0D9488] dark:text-[#00DC82] opacity-80 animate-float-card">
                <Send className="w-8 h-8 rotate-12" />
              </div>
            </div>

            {/* 4 Interactive Step Cards with Timeline Dots */}
            <div className="relative">
              {/* Desktop timeline dashed connector line */}
              <div className="hidden lg:block absolute top-12 left-12 right-12 h-0.5 border-t-2 border-dashed border-[#0D9488]/40 dark:border-[#00DC82]/30 -z-0" />

              <div className="relative z-10 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
                
                {/* Step 1: Upload Resume */}
                <div className="rounded-2xl p-6 bg-white dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] shadow-soft-sm dark:shadow-[0_4px_20px_rgba(0,0,0,0.5)] hover:-translate-y-1 dark:hover:border-[#00DC82]/40 transition-all duration-300 space-y-3 text-left">
                  <div className="flex items-center justify-between">
                    <div className="w-12 h-12 rounded-xl bg-teal-50 dark:bg-[#00DC82]/10 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center font-bold text-lg shadow-soft-xs">
                      <FileText className="w-6 h-6" />
                    </div>
                    <span className="text-xs font-bold text-[#0D9488] dark:text-[#00DC82] bg-teal-50 dark:bg-[#00DC82]/15 px-2.5 py-1 rounded-full">
                      01
                    </span>
                  </div>
                  <h4 className="text-lg font-bold text-[#0F172A] dark:text-white">Upload Resume</h4>
                  <p className="text-sm text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                    Upload your PDF or DOCX resume. We extract your skills, projects, and work history.
                  </p>
                </div>

                {/* Step 2: Add Job Target */}
                <div className="rounded-2xl p-6 bg-white dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] shadow-soft-sm dark:shadow-[0_4px_20px_rgba(0,0,0,0.5)] hover:-translate-y-1 dark:hover:border-amber-500/40 transition-all duration-300 space-y-3 text-left">
                  <div className="flex items-center justify-between">
                    <div className="w-12 h-12 rounded-xl bg-amber-50 dark:bg-amber-950/40 text-[#D97706] flex items-center justify-center font-bold text-lg shadow-soft-xs">
                      <Target className="w-6 h-6" />
                    </div>
                    <span className="text-xs font-bold text-[#D97706] bg-amber-50 dark:bg-amber-950/60 px-2.5 py-1 rounded-full">
                      02
                    </span>
                  </div>
                  <h4 className="text-lg font-bold text-[#0F172A] dark:text-white">Add Job Target</h4>
                  <p className="text-sm text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                    Review extracted details and optionally add a target job description.
                  </p>
                </div>

                {/* Step 3: Conduct Interview */}
                <div className="rounded-2xl p-6 bg-white dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] shadow-soft-sm dark:shadow-[0_4px_20px_rgba(0,0,0,0.5)] hover:-translate-y-1 dark:hover:border-purple-500/40 transition-all duration-300 space-y-3 text-left">
                  <div className="flex items-center justify-between">
                    <div className="w-12 h-12 rounded-xl bg-purple-50 dark:bg-purple-950/40 text-purple-600 flex items-center justify-center font-bold text-lg shadow-soft-xs">
                      <Users className="w-6 h-6" />
                    </div>
                    <span className="text-xs font-bold text-purple-600 bg-purple-50 dark:bg-purple-950/60 px-2.5 py-1 rounded-full">
                      03
                    </span>
                  </div>
                  <h4 className="text-lg font-bold text-[#0F172A] dark:text-white">Conduct Interview</h4>
                  <p className="text-sm text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                    Answer technical, project, and behavioral questions through voice or text.
                  </p>
                </div>

                {/* Step 4: Get Feedback */}
                <div className="rounded-2xl p-6 bg-white dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] shadow-soft-sm dark:shadow-[0_4px_20px_rgba(0,0,0,0.5)] hover:-translate-y-1 dark:hover:border-[#00DC82]/40 transition-all duration-300 space-y-3 text-left">
                  <div className="flex items-center justify-between">
                    <div className="w-12 h-12 rounded-xl bg-emerald-50 dark:bg-[#00DC82]/10 text-emerald-600 dark:text-[#00DC82] flex items-center justify-center font-bold text-lg shadow-soft-xs">
                      <BarChart3 className="w-6 h-6" />
                    </div>
                    <span className="text-xs font-bold text-emerald-600 dark:text-[#00DC82] bg-emerald-50 dark:bg-[#00DC82]/15 px-2.5 py-1 rounded-full">
                      04
                    </span>
                  </div>
                  <h4 className="text-lg font-bold text-[#0F172A] dark:text-white">Get Feedback</h4>
                  <p className="text-sm text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                    Receive scores, missed concepts, exemplary answers, and a personalized study roadmap.
                  </p>
                </div>

              </div>
            </div>
          </div>
        </section>

        {/* ========================================================================= */}
        {/* FEATURES & INTERNAL ARCHITECTURE: INTERACTIVE EXPLODED-VIEW SHOWCASE      */}
        {/* ========================================================================= */}
        <section id="features" className="py-20 bg-white dark:bg-[#000000] border-b border-[#E8E5DF] dark:border-white/[0.08] scroll-mt-24 transition-colors">
          <div className="max-w-[1380px] mx-auto px-4 sm:px-6 lg:px-8 space-y-16">
            
            {/* Top Row: Grounded in Real Engineering Principles */}
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
              
              {/* Left Side: 3D Laptop with Checklist & Plant Asset */}
              <div className="lg:col-span-5 flex justify-center">
                <div className="relative w-full max-w-md p-4 rounded-3xl bg-[#FAF8F5] dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] shadow-soft-lg dark:shadow-[0_4px_24px_rgba(0,0,0,0.7)] group hover:scale-[1.02] transition-transform duration-300">
                  <img
                    src="/images/features-3d-laptop.png"
                    alt="PrepPulse Real Engineering Verification"
                    className="w-full h-auto object-contain rounded-2xl animate-float-3d"
                  />
                </div>
              </div>

              {/* Right Side: Editorial Heading & 4 Feature Items */}
              <div className="lg:col-span-7 space-y-6 text-left">
                <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-surface-subtle dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] text-xs sm:text-[13px] font-semibold text-[#0F172A] dark:text-white">
                  <Shield className="w-4 h-4 text-[#0D9488] dark:text-[#00DC82]" />
                  <span>Honest, Evidence-Based Preparation</span>
                </div>

                <h2 className="text-3xl sm:text-4xl font-extrabold text-[#0F172A] dark:text-white tracking-tight leading-tight">
                  Grounded in Real Engineering Principles. <span className="text-[#0D9488] dark:text-[#00DC82]">No Gimmicks.</span>
                </h2>

                <p className="text-base sm:text-[17px] text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
                  Unlike generic chat interfaces, PrepPulse evaluates your responses using defined engineering rubrics and your actual background.
                </p>
                
                {/* 4 Feature Items */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-5 pt-2">
                  
                  {/* Feature 1: Project-Specific Inquiries */}
                  <div className="flex items-start gap-3.5 p-3 rounded-2xl hover:bg-[#FAF8F5] dark:hover:bg-[#0A0A0A]/80 transition-colors">
                    <div className="w-10 h-10 rounded-xl bg-teal-50 dark:bg-[#00DC82]/10 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shrink-0 mt-0.5">
                      <Code2 className="w-5 h-5" />
                    </div>
                    <div>
                      <h4 className="text-base font-bold text-[#0F172A] dark:text-white">Project-Specific Inquiries</h4>
                      <p className="text-xs sm:text-sm text-[#475569] dark:text-[#A1A1AA] mt-1 leading-relaxed font-normal">
                        We scrutinize your actual architectural choices—concurrency, databases, caching, and more.
                      </p>
                    </div>
                  </div>

                  {/* Feature 2: Targeted Improvement Plans */}
                  <div className="flex items-start gap-3.5 p-3 rounded-2xl hover:bg-[#FAF8F5] dark:hover:bg-[#0A0A0A]/80 transition-colors">
                    <div className="w-10 h-10 rounded-xl bg-teal-50 dark:bg-[#00DC82]/10 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shrink-0 mt-0.5">
                      <Target className="w-5 h-5" />
                    </div>
                    <div>
                      <h4 className="text-base font-bold text-[#0F172A] dark:text-white">Targeted Improvement Plans</h4>
                      <p className="text-xs sm:text-sm text-[#475569] dark:text-[#A1A1AA] mt-1 leading-relaxed font-normal">
                        Get prioritized study topics with links to official documentation and references.
                      </p>
                    </div>
                  </div>

                  {/* Feature 3: Fair, Accent-Agnostic Rubrics */}
                  <div className="flex items-start gap-3.5 p-3 rounded-2xl hover:bg-[#FAF8F5] dark:hover:bg-[#0A0A0A]/80 transition-colors">
                    <div className="w-10 h-10 rounded-xl bg-teal-50 dark:bg-[#00DC82]/10 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shrink-0 mt-0.5">
                      <Shield className="w-5 h-5" />
                    </div>
                    <div>
                      <h4 className="text-base font-bold text-[#0F172A] dark:text-white">Fair, Accent-Agnostic Rubrics</h4>
                      <p className="text-xs sm:text-sm text-[#475569] dark:text-[#A1A1AA] mt-1 leading-relaxed font-normal">
                        Scoring is based on conceptual accuracy, completeness, and engineering reasoning.
                      </p>
                    </div>
                  </div>

                  {/* Feature 4: Resume Privacy & Session Isolation */}
                  <div className="flex items-start gap-3.5 p-3 rounded-2xl hover:bg-[#FAF8F5] dark:hover:bg-[#0A0A0A]/80 transition-colors">
                    <div className="w-10 h-10 rounded-xl bg-teal-50 dark:bg-[#00DC82]/10 text-[#0D9488] dark:text-[#00DC82] flex items-center justify-center shrink-0 mt-0.5">
                      <Lock className="w-5 h-5" />
                    </div>
                    <div>
                      <h4 className="text-base font-bold text-[#0F172A] dark:text-white">Resume Privacy & Session Isolation</h4>
                      <p className="text-xs sm:text-sm text-[#475569] dark:text-[#A1A1AA] mt-1 leading-relaxed font-normal">
                        Your data is private, used only for interviews, and never for public AI training.
                      </p>
                    </div>
                  </div>

                </div>
              </div>

            </div>
          </div>
        </section>

        {/* Ready to Begin Callout Banner */}
        <section className="py-14 bg-[#FAF8F5] dark:bg-[#000000] transition-colors">
          <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="bg-white dark:bg-[#0A0A0A] border border-[#E8E5DF] dark:border-white/[0.08] rounded-3xl p-8 sm:p-10 text-center space-y-6 shadow-soft-md dark:shadow-[0_8px_32px_rgba(0,0,0,0.7)]">
              <h3 className="text-2xl sm:text-3xl font-extrabold text-[#0F172A] dark:text-white">
                Ready to begin your preparation?
              </h3>
              <p className="text-base text-[#475569] dark:text-[#A1A1AA] max-w-xl mx-auto font-normal">
                Try the full interview experience in Guest Mode with zero commitment, or create a free candidate account to track your progress and export detailed PDF reports.
              </p>
              <div className="flex flex-col sm:flex-row items-center justify-center gap-4 pt-2">
                <Button
                  size="lg"
                  variant="primary"
                  className="w-full sm:w-auto rounded-full bg-[#0D9488] hover:bg-[#0F766E] dark:bg-[#00DC82] dark:hover:bg-[#10B981] text-white dark:text-[#000000] shadow-teal-glow dark:shadow-[0_0_24px_rgba(0,220,130,0.4)] text-[15px] font-bold px-8 py-3.5 transition-all hover:scale-105"
                  onClick={() => handleStart()}
                >
                  Start Practising Now
                </Button>
                <Button
                  size="lg"
                  variant="outline"
                  className="w-full sm:w-auto rounded-full border-[#E8E5DF] dark:border-white/[0.12] bg-white dark:bg-white/[0.04] text-[#0F172A] dark:text-white text-[15px] font-semibold px-7 py-3.5 transition-all hover:bg-surface-subtle dark:hover:bg-white/[0.08]"
                  onClick={() => navigate('/auth')}
                >
                  Sign In or Create Account
                </Button>
              </div>
            </div>
          </div>
        </section>

      </main>

      <Footer />
    </div>
  );
};
