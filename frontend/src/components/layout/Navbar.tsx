import React, { useState, useEffect } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { Menu, X, ArrowRight, User as UserIcon, LogOut, History, Sun, Moon, Edit3, Check } from 'lucide-react';
import { Button } from '../common/Button';
import { Badge } from '../common/Badge';
import { useTheme } from '../../context/ThemeContext';
import { authService } from '../../services/auth-service';
import { UserDto } from '../../types';

export interface NavbarProps {
  user?: { fullName: string; isGuest: boolean } | null;
  onLogout?: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({ user: propUser, onLogout }) => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [isEditNameOpen, setIsEditNameOpen] = useState(false);
  const [newUsername, setNewUsername] = useState('');
  const [currentUser, setCurrentUser] = useState<UserDto | null>(() => {
    return propUser ? { id: '', fullName: propUser.fullName, email: '', isGuest: propUser.isGuest } : authService.getCurrentUser();
  });

  const navigate = useNavigate();
  const location = useLocation();
  const { theme, toggleTheme } = useTheme();

  // Sync user state on storage or custom event updates
  useEffect(() => {
    const updateUser = () => {
      if (propUser) {
        setCurrentUser({ id: '', fullName: propUser.fullName, email: '', isGuest: propUser.isGuest });
      } else {
        setCurrentUser(authService.getCurrentUser());
      }
    };

    updateUser();
    window.addEventListener('preppulse_user_updated', updateUser);
    window.addEventListener('storage', updateUser);
    return () => {
      window.removeEventListener('preppulse_user_updated', updateUser);
      window.removeEventListener('storage', updateUser);
    };
  }, [propUser]);

  const isCurrent = (path: string) => location.pathname === path;

  // Handles smooth scrolling to anchor sections from any page
  const handleSectionClick = (sectionId: string) => {
    setMobileMenuOpen(false);
    if (location.pathname === '/') {
      const element = document.getElementById(sectionId);
      if (element) {
        element.scrollIntoView({ behavior: 'smooth' });
      }
    } else {
      navigate(`/#${sectionId}`);
    }
  };

  const handleLogout = () => {
    authService.logout();
    setCurrentUser(null);
    if (onLogout) {
      onLogout();
    } else {
      navigate('/auth');
    }
  };

  const handleSaveUsername = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newUsername.trim()) return;
    const updated = authService.updateDisplayName(newUsername.trim());
    if (updated) {
      setCurrentUser(updated);
    }
    setIsEditNameOpen(false);
  };

  return (
    <>
      <header className="sticky top-0 z-40 w-full bg-[#FAF8F5]/80 dark:bg-[#000000]/75 backdrop-blur-md border-b border-teal/15 dark:border-[#00DC82]/15 transition-colors duration-200 relative">
        {/* Subtle luminous emerald-teal top-line accent for both Light & Dark themes */}
        <div className="absolute top-0 left-0 right-0 h-[1.5px] bg-gradient-to-r from-transparent via-[#0D9488]/40 dark:via-[#00DC82]/60 to-transparent pointer-events-none" />
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between h-16 sm:h-20">
            {/* Brand Logo */}
            <Link to="/" className="flex items-center gap-3 group focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:outline-none rounded-btn p-1">
              <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-gradient-to-tr from-[#0d9488] to-[#14b8a6] dark:from-[#00DC82] dark:to-[#10B981] flex items-center justify-center text-white dark:text-[#000000] font-bold text-lg sm:text-xl shadow-teal-glow dark:shadow-[0_0_16px_rgba(0,220,130,0.4)] group-hover:scale-105 transition-transform duration-200">
                P
              </div>
              <div className="flex flex-col text-left">
                <span className="font-extrabold text-xl sm:text-2xl tracking-tight text-navy dark:text-white leading-none">
                  PrepPulse<span className="text-teal dark:text-[#00DC82]">.ai</span>
                </span>
                <span className="text-[10px] sm:text-[11px] font-semibold text-mutedSlate dark:text-[#A1A1AA] tracking-wider uppercase mt-0.5">
                  AI Interview Prep
                </span>
              </div>
            </Link>

            {/* Desktop Navigation Links */}
            <nav className="hidden md:flex items-center gap-7">
              <button
                onClick={() => handleSectionClick('features')}
                className="text-[15px] font-medium text-mutedSlate dark:text-[#94A3B8] hover:text-navy dark:hover:text-[#00DC82] transition-colors cursor-pointer focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:outline-none rounded-btn px-2 py-1"
              >
                Features
              </button>
              <button
                onClick={() => handleSectionClick('how-it-works')}
                className="text-[15px] font-medium text-mutedSlate dark:text-[#94A3B8] hover:text-navy dark:hover:text-[#00DC82] transition-colors cursor-pointer focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:outline-none rounded-btn px-2 py-1"
              >
                How It Works
              </button>
              <button
                onClick={() => handleSectionClick('modes')}
                className="text-[15px] font-medium text-mutedSlate dark:text-[#94A3B8] hover:text-navy dark:hover:text-[#00DC82] transition-colors cursor-pointer focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:outline-none rounded-btn px-2 py-1"
              >
                Practice Modes
              </button>
              <Link
                to="/history"
                className={`text-[15px] font-medium transition-colors flex items-center gap-1.5 cursor-pointer focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:outline-none rounded-btn px-2 py-1 ${
                  isCurrent('/history')
                    ? 'text-teal dark:text-[#00DC82] font-semibold'
                    : 'text-mutedSlate dark:text-[#94A3B8] hover:text-navy dark:hover:text-[#00DC82]'
                }`}
              >
                <History className="w-4 h-4 shrink-0" />
                <span>History</span>
              </Link>
            </nav>

            {/* Desktop Controls (Theme Toggle + Auth + Logout + CTA) */}
            <div className="hidden md:flex items-center gap-3">
              {/* Theme Toggle Button */}
              <button
                onClick={toggleTheme}
                className="p-2.5 rounded-full text-mutedSlate dark:text-slate-300 hover:text-navy dark:hover:text-white bg-surface-subtle dark:bg-white/[0.04] border border-coolGray-border dark:border-white/[0.1] transition-all duration-200 hover:scale-105 cursor-pointer focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:outline-none"
                title={`Switch to ${theme === 'light' ? 'Dark' : 'Light'} Mode`}
                aria-label="Toggle Theme"
              >
                {theme === 'light' ? (
                  <Moon className="w-4 h-4 text-slate-700" />
                ) : (
                  <Sun className="w-4 h-4 text-amber-400" />
                )}
              </button>

              {currentUser ? (
                <div className="flex items-center gap-2.5">
                  {/* Clickable User Pill (Shows Display Username - Never Raw Email) */}
                  <button
                    type="button"
                    onClick={() => {
                      setNewUsername(currentUser.fullName);
                      setIsEditNameOpen(true);
                    }}
                    className="flex items-center gap-2 px-3 py-1.5 rounded-full bg-surface-subtle dark:bg-[#0A0A0A] border border-coolGray-border dark:border-white/[0.08] hover:border-teal/50 dark:hover:border-[#00DC82]/40 transition-all cursor-pointer group"
                    title="Click to change your display name"
                  >
                    <UserIcon className="w-4 h-4 text-teal dark:text-[#00DC82]" />
                    <span className="text-[13.5px] sm:text-[14.5px] font-bold text-[#0F172A] dark:text-white truncate max-w-[140px]">
                      {currentUser.fullName}
                    </span>
                    <Edit3 className="w-3 h-3 text-mutedSlate dark:text-[#94A3B8] opacity-60 group-hover:opacity-100 group-hover:text-teal group-hover:dark:text-[#00DC82] transition-all" />
                    {currentUser.isGuest ? (
                      <Badge variant="warning" size="sm" className="text-[11px] font-semibold px-2 py-0.5">Guest</Badge>
                    ) : (
                      <Badge variant="teal" size="sm" className="text-[11px] font-semibold px-2 py-0.5">Candidate</Badge>
                    )}
                  </button>

                  {/* Prominent, Dedicated Log Out Button */}
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="flex items-center gap-1.5 px-3 py-1.5 rounded-full text-xs sm:text-[13px] font-semibold text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 hover:bg-rose-100 dark:hover:bg-rose-900/50 border border-rose-200 dark:border-rose-800/60 transition-all cursor-pointer shadow-soft-xs hover:scale-105 active:scale-95"
                    title="Log Out of Session"
                    aria-label="Log Out"
                  >
                    <LogOut className="w-3.5 h-3.5" />
                    <span>Log Out</span>
                  </button>

                  <Button
                    size="sm"
                    variant="primary"
                    onClick={() => navigate('/resume-upload')}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                    className="rounded-full bg-[#0d9488] hover:bg-[#0f766e] dark:bg-[#00DC82] dark:hover:bg-[#10B981] text-white dark:text-[#000000] shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)] text-[14px] sm:text-[15px] font-bold px-5 py-2 transition-all hover:scale-105"
                  >
                    New Practice
                  </Button>
                </div>
              ) : (
                <div className="flex items-center gap-3">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => navigate('/auth')}
                    className="text-[14px] sm:text-[15px] font-medium text-mutedSlate dark:text-[#A1A1AA] hover:text-navy dark:hover:text-[#00DC82]"
                  >
                    Sign In
                  </Button>
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={() => navigate('/resume-upload')}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                    className="rounded-full bg-[#0d9488] hover:bg-[#0f766e] dark:bg-[#00DC82] dark:hover:bg-[#10B981] text-white dark:text-[#000000] text-[14px] sm:text-[15px] font-bold shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)] px-5 py-2 transition-all hover:scale-105"
                  >
                    New Practice
                  </Button>
                </div>
              )}
            </div>

            {/* Mobile Right Controls: Theme Toggle + Menu Button */}
            <div className="flex items-center gap-2 md:hidden">
              <button
                onClick={toggleTheme}
                className="p-2 rounded-full text-mutedSlate dark:text-slate-300 bg-surface-subtle dark:bg-white/[0.04] border border-coolGray-border dark:border-white/[0.1] focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82]"
                aria-label="Toggle Theme"
              >
                {theme === 'light' ? <Moon className="w-4 h-4" /> : <Sun className="w-4 h-4 text-amber-400" />}
              </button>
              <button
                onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
                className="p-2 rounded-btn text-mutedSlate dark:text-slate-300 hover:text-charcoal hover:dark:text-white bg-surface-subtle dark:bg-white/[0.04] border border-coolGray-border dark:border-white/[0.1] focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82]"
                aria-label="Toggle Menu"
                aria-expanded={mobileMenuOpen}
              >
                {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
              </button>
            </div>
          </div>
        </div>

        {/* Mobile Drawer */}
        {mobileMenuOpen && (
          <div className="md:hidden border-b border-coolGray-border dark:border-white/[0.08] bg-white dark:bg-[#000000] px-4 pt-3 pb-6 space-y-4 animate-in fade-in-0 duration-150">
            <nav className="flex flex-col space-y-2 text-left">
              <button
                onClick={() => handleSectionClick('features')}
                className="text-[16px] font-medium text-charcoal dark:text-white hover:text-teal dark:hover:text-[#00DC82] py-2 text-left"
              >
                Features
              </button>
              <button
                onClick={() => handleSectionClick('how-it-works')}
                className="text-[16px] font-medium text-charcoal dark:text-white hover:text-teal dark:hover:text-[#00DC82] py-2 text-left"
              >
                How It Works
              </button>
              <button
                onClick={() => handleSectionClick('modes')}
                className="text-[16px] font-medium text-charcoal dark:text-white hover:text-teal dark:hover:text-[#00DC82] py-2 text-left"
              >
                Practice Modes
              </button>
              <Link
                to="/history"
                onClick={() => setMobileMenuOpen(false)}
                className="text-[16px] font-medium text-charcoal dark:text-white hover:text-teal dark:hover:text-[#00DC82] py-2 flex items-center gap-2"
              >
                <History className="w-4 h-4 shrink-0" />
                <span>History</span>
              </Link>
            </nav>

            <div className="pt-3 border-t border-coolGray-border dark:border-white/[0.08] flex flex-col gap-2.5">
              {currentUser ? (
                <div className="space-y-3">
                  <div className="flex items-center justify-between text-sm text-mutedSlate dark:text-[#A1A1AA] font-semibold p-2.5 rounded-xl bg-surface-subtle dark:bg-[#0A0A0A] border dark:border-white/[0.08]">
                    <div className="flex items-center gap-2">
                      <UserIcon className="w-4 h-4 text-teal dark:text-[#00DC82]" />
                      <span className="text-charcoal dark:text-white font-bold">{currentUser.fullName}</span>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        setNewUsername(currentUser.fullName);
                        setIsEditNameOpen(true);
                      }}
                      className="text-xs text-teal dark:text-[#00DC82] font-semibold hover:underline flex items-center gap-1"
                    >
                      <Edit3 className="w-3 h-3" /> Edit
                    </button>
                  </div>

                  <Button
                    className="w-full text-[15px]"
                    variant="primary"
                    onClick={() => {
                      setMobileMenuOpen(false);
                      navigate('/resume-upload');
                    }}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                  >
                    New Practice
                  </Button>

                  {/* Prominent Mobile Log Out Button */}
                  <Button
                    className="w-full text-[15px] border-rose-200 dark:border-rose-800 text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/40 font-semibold"
                    variant="outline"
                    onClick={() => {
                      setMobileMenuOpen(false);
                      handleLogout();
                    }}
                    leftIcon={<LogOut className="w-4 h-4" />}
                  >
                    Log Out
                  </Button>
                </div>
              ) : (
                <div className="flex flex-col gap-2.5">
                  <Button
                    className="w-full text-[15px]"
                    variant="outline"
                    onClick={() => {
                      setMobileMenuOpen(false);
                      navigate('/auth');
                    }}
                  >
                    Sign In
                  </Button>
                  <Button
                    className="w-full text-[15px] shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)]"
                    variant="primary"
                    onClick={() => {
                      setMobileMenuOpen(false);
                      navigate('/resume-upload');
                    }}
                    rightIcon={<ArrowRight className="w-4 h-4" />}
                  >
                    Start Practising
                  </Button>
                </div>
              )}
            </div>
          </div>
        )}
      </header>

      {/* Edit Display Username Modal */}
      {isEditNameOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-navy/60 dark:bg-black/80 backdrop-blur-sm animate-fade-in">
          <div className="w-full max-w-md bg-white dark:bg-[#0A0A0A] rounded-2xl shadow-soft-2xl dark:shadow-[0_8px_32px_rgba(0,0,0,0.8)] border border-coolGray-border dark:border-white/[0.08] p-6 space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 text-lg font-bold text-[#0F172A] dark:text-white">
                <UserIcon className="w-5 h-5 text-teal dark:text-[#00DC82]" />
                <span>Your Display Username</span>
              </div>
              <button
                type="button"
                onClick={() => setIsEditNameOpen(false)}
                className="p-1 rounded-lg text-mutedSlate hover:text-charcoal dark:hover:text-white hover:bg-surface-subtle dark:hover:bg-white/[0.05]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <p className="text-xs sm:text-sm text-[#475569] dark:text-[#A1A1AA] leading-relaxed font-normal">
              Enter your preferred username or full name. This name is used in AI greetings, questions, and performance evaluations. Your email address is kept private and never displayed.
            </p>

            <form onSubmit={handleSaveUsername} className="space-y-4 pt-1">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-mutedSlate dark:text-[#A1A1AA] mb-1.5">
                  Preferred Username / Display Name
                </label>
                <input
                  type="text"
                  required
                  autoFocus
                  value={newUsername}
                  onChange={(e) => setNewUsername(e.target.value)}
                  placeholder="e.g. Priyanshu Sharma"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-coolGray-border dark:border-white/[0.1] bg-[#FAF8F5] dark:bg-[#0F0F0F] text-[#0F172A] dark:text-white font-medium text-sm sm:text-base focus:outline-none focus:ring-2 focus:ring-teal dark:focus:ring-[#00DC82]"
                />
              </div>

              <div className="flex items-center justify-end gap-2.5 pt-2">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => setIsEditNameOpen(false)}
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  variant="primary"
                  size="sm"
                  rightIcon={<Check className="w-4 h-4" />}
                  className="bg-[#0D9488] hover:bg-[#0F766E] dark:bg-[#00DC82] dark:hover:bg-[#10B981] dark:text-[#000000] font-bold shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)]"
                >
                  Save Username
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
};
