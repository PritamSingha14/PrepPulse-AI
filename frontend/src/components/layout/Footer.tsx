import React from 'react';
import { Target, ShieldCheck, FileText, HelpCircle } from 'lucide-react';
import { Link, useNavigate, useLocation } from 'react-router-dom';

export const Footer: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();

  const handleScrollTo = (sectionId: string) => {
    if (location.pathname === '/') {
      const el = document.getElementById(sectionId);
      if (el) el.scrollIntoView({ behavior: 'smooth' });
    } else {
      navigate(`/#${sectionId}`);
    }
  };

  return (
    <footer className="border-t border-coolGray-border dark:border-white/[0.08] bg-white dark:bg-[#000000] text-mutedSlate dark:text-[#A1A1AA] text-sm transition-colors duration-200">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-10 mb-12">
          {/* Brand Column */}
          <div className="space-y-3.5 text-left">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-lg bg-navy dark:bg-[#0A0A0A] border border-transparent dark:border-white/[0.1] flex items-center justify-center text-teal dark:text-[#00DC82]">
                <Target className="w-4.5 h-4.5 text-teal dark:text-[#00DC82]" />
              </div>
              <span className="font-extrabold text-navy dark:text-white text-[19px] sm:text-[20px] tracking-tight">
                Prep<span className="text-teal dark:text-[#00DC82]">Pulse</span> AI
              </span>
            </div>
            <p className="text-[14px] sm:text-[15px] leading-relaxed text-mutedSlate dark:text-[#A1A1AA]">
              A high-precision career readiness and mock interview platform helping engineers and candidates master technical and behavioral discussions with evidence-based scoring.
            </p>
          </div>

          {/* Practice Modes */}
          <div className="text-left">
            <h4 className="text-[12px] sm:text-[13px] font-bold uppercase tracking-wider text-charcoal dark:text-white mb-4">
              Practice Modes
            </h4>
            <ul className="space-y-2.5 text-[14px] sm:text-[15px]">
              <li>
                <button
                  onClick={() => handleScrollTo('modes')}
                  className="hover:text-teal dark:hover:text-[#00DC82] transition-colors text-left cursor-pointer"
                >
                  Voice Mock Interview
                </button>
              </li>
              <li>
                <button
                  onClick={() => handleScrollTo('modes')}
                  className="hover:text-teal dark:hover:text-[#00DC82] transition-colors text-left cursor-pointer"
                >
                  MCQ Diagnostic Assessment
                </button>
              </li>
              <li>
                <button
                  onClick={() => handleScrollTo('modes')}
                  className="hover:text-teal dark:hover:text-[#00DC82] transition-colors text-left cursor-pointer"
                >
                  Combined Oral & Written Round
                </button>
              </li>
              <li>
                <Link to="/resume-upload" className="hover:text-teal dark:hover:text-[#00DC82] transition-colors">
                  Project Deep-Dive Technicals
                </Link>
              </li>
            </ul>
          </div>

          {/* Candidate Tools */}
          <div className="text-left">
            <h4 className="text-[12px] sm:text-[13px] font-bold uppercase tracking-wider text-charcoal dark:text-white mb-4">
              Candidate Tools
            </h4>
            <ul className="space-y-2.5 text-[14px] sm:text-[15px]">
              <li>
                <Link to="/resume-upload" className="hover:text-teal dark:hover:text-[#00DC82] transition-colors">
                  Resume Skill Extraction
                </Link>
              </li>
              <li>
                <Link to="/job-description" className="hover:text-teal dark:hover:text-[#00DC82] transition-colors">
                  Job Description Matcher
                </Link>
              </li>
              <li>
                <Link to="/history" className="hover:text-teal dark:hover:text-[#00DC82] transition-colors">
                  Performance History
                </Link>
              </li>
              <li>
                <button
                  onClick={() => handleScrollTo('how-it-works')}
                  className="hover:text-teal dark:hover:text-[#00DC82] transition-colors text-left cursor-pointer"
                >
                  4-Step Assessment Flow
                </button>
              </li>
            </ul>
          </div>

          {/* Trust & Security */}
          <div className="text-left space-y-3.5">
            <h4 className="text-[12px] sm:text-[13px] font-bold uppercase tracking-wider text-charcoal dark:text-white">
              Security & Privacy
            </h4>
            <p className="text-[14px] leading-relaxed text-mutedSlate dark:text-[#A1A1AA]">
              We never fabricate user counts or test scores. Candidate resumes and transcripts are securely isolated in private sessions.
            </p>
            <div className="flex items-center gap-2 text-[14px] sm:text-[15px] text-charcoal dark:text-white font-semibold pt-1">
              <ShieldCheck className="w-5 h-5 text-teal dark:text-[#00DC82] shrink-0" />
              <span>Private & Candidate-Centric</span>
            </div>
          </div>
        </div>

        {/* Bottom Bar */}
        <div className="pt-8 border-t border-coolGray-border dark:border-white/[0.08] flex flex-col sm:flex-row items-center justify-between text-[13px] sm:text-[14px] gap-4 text-mutedSlate dark:text-[#A1A1AA]">
          <p>© {new Date().getFullYear()} PrepPulse AI Platform. Built for engineering candidates.</p>
          <div className="flex items-center gap-6">
            <span className="flex items-center gap-1.5 hover:text-teal dark:hover:text-[#00DC82] transition-colors cursor-pointer">
              <FileText className="w-4 h-4 text-teal dark:text-[#00DC82]" /> Fair Rubric Evaluation
            </span>
            <span className="flex items-center gap-1.5 hover:text-teal dark:hover:text-[#00DC82] transition-colors cursor-pointer">
              <HelpCircle className="w-4 h-4 text-teal dark:text-[#00DC82]" /> Engineering Docs
            </span>
          </div>
        </div>
      </div>
    </footer>
  );
};
