import React, { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { Target, Lock, Mail, User as UserIcon, ArrowRight, ShieldCheck, Check } from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Input } from '../components/common/Input';
import { authService } from '../services/auth-service';

const loginSchema = z.object({
  email: z.string().email('Please enter a valid email address'),
  password: z.string().min(6, 'Password must be at least 6 characters'),
  username: z.string().optional(),
});

const registerSchema = z.object({
  fullName: z.string().min(2, 'Name must be at least 2 characters'),
  email: z.string().email('Please enter a valid email address'),
  password: z.string().min(8, 'Password must be at least 8 characters for security'),
});

type LoginFormData = z.infer<typeof loginSchema>;
type RegisterFormData = z.infer<typeof registerSchema>;

export const AuthPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const initialMode = searchParams.get('mode') === 'signup' ? 'signup' : 'signin';
  const redirectTarget = searchParams.get('redirect') || '/resume-upload';

  const [mode, setMode] = useState<'signin' | 'signup'>(initialMode);
  const [serverError, setServerError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [guestName, setGuestName] = useState('');
  const navigate = useNavigate();

  const {
    register: loginRegister,
    handleSubmit: handleLoginSubmit,
    formState: { errors: loginErrors },
  } = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
  });

  const {
    register: regRegister,
    handleSubmit: handleRegisterSubmit,
    formState: { errors: regErrors },
  } = useForm<RegisterFormData>({
    resolver: zodResolver(registerSchema),
  });

  const onLogin = async (data: LoginFormData) => {
    setIsLoading(true);
    setServerError(null);
    try {
      await authService.login(data);
      navigate(redirectTarget);
    } catch (err: any) {
      setServerError(err.message || 'Login failed. Please check your credentials.');
    } finally {
      setIsLoading(false);
    }
  };

  const onRegister = async (data: RegisterFormData) => {
    setIsLoading(true);
    setServerError(null);
    try {
      await authService.register(data);
      navigate(redirectTarget);
    } catch (err: any) {
      setServerError(err.message || 'Registration failed. Please try again.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleGuest = async () => {
    setIsLoading(true);
    try {
      const chosen = guestName.trim() ? guestName.trim() : 'Candidate';
      await authService.continueAsGuest(chosen);
      navigate(redirectTarget);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex flex-col justify-center bg-surface-bg dark:bg-[#000000] py-12 px-4 sm:px-6 lg:px-8 transition-colors">
      <div className="sm:mx-auto sm:w-full sm:max-w-md text-center space-y-3">
        <div
          onClick={() => navigate('/')}
          className="inline-flex items-center gap-2.5 cursor-pointer group"
        >
          <div className="w-11 h-11 rounded-xl bg-navy dark:bg-[#0A0A0A] border border-transparent dark:border-white/[0.1] flex items-center justify-center text-teal dark:text-[#00DC82] shadow-soft-sm group-hover:scale-105 transition-all">
            <Target className="w-6 h-6 text-teal dark:text-[#00DC82]" />
          </div>
          <span className="text-2xl font-bold tracking-tight text-navy dark:text-white">
            Prep<span className="text-teal dark:text-[#00DC82]">Pulse</span> AI
          </span>
        </div>
        <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-navy dark:text-white">
          {mode === 'signin' ? 'Sign in to your account' : 'Create candidate profile'}
        </h2>
        <p className="text-sm sm:text-base text-mutedSlate dark:text-[#A1A1AA] leading-relaxed max-w-sm mx-auto">
          Ground your mock interviews in your verified background and track preparation progress over time.
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md">
        <Card className="border-coolGray-border dark:border-white/[0.08] bg-white dark:bg-[#0A0A0A] shadow-soft-md dark:shadow-[0_8px_32px_rgba(0,0,0,0.7)] p-6 sm:p-8">
          {/* Tabs */}
          <div role="tablist" aria-label="Authentication Options" className="flex border-b border-coolGray-border dark:border-white/[0.08] mb-6">
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'signin'}
              onClick={() => { setMode('signin'); setServerError(null); }}
              className={`flex-1 py-3 text-sm sm:text-[15px] font-semibold text-center border-b-2 transition-colors cursor-pointer ${
                mode === 'signin'
                  ? 'border-teal dark:border-[#00DC82] text-teal dark:text-[#00DC82]'
                  : 'border-transparent text-mutedSlate dark:text-[#A1A1AA] hover:text-charcoal dark:hover:text-white'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'signup'}
              onClick={() => { setMode('signup'); setServerError(null); }}
              className={`flex-1 py-3 text-sm sm:text-[15px] font-semibold text-center border-b-2 transition-colors cursor-pointer ${
                mode === 'signup'
                  ? 'border-teal dark:border-[#00DC82] text-teal dark:text-[#00DC82]'
                  : 'border-transparent text-mutedSlate dark:text-[#A1A1AA] hover:text-charcoal dark:hover:text-white'
              }`}
            >
              Create Account
            </button>
          </div>

          {serverError && (
            <div className="mb-4 p-3.5 rounded-btn bg-status-error-bg text-status-error text-sm font-medium border border-status-error/20">
              {serverError}
            </div>
          )}

          {mode === 'signin' ? (
            <form onSubmit={handleLoginSubmit(onLogin)} className="space-y-4">
              <Input
                label="Email Address"
                type="email"
                placeholder="candidate@example.com"
                leftIcon={<Mail className="w-4 h-4" />}
                error={loginErrors.email?.message}
                {...loginRegister('email')}
              />
              <Input
                label="Password"
                type="password"
                placeholder="••••••••"
                leftIcon={<Lock className="w-4 h-4" />}
                error={loginErrors.password?.message}
                {...loginRegister('password')}
              />
              <Input
                label="Display Username / Name (Optional)"
                type="text"
                placeholder="e.g. Priyanshu Sharma"
                leftIcon={<UserIcon className="w-4 h-4" />}
                error={loginErrors.username?.message}
                {...loginRegister('username')}
              />

              <Button
                type="submit"
                variant="primary"
                className="w-full mt-2 text-sm sm:text-base font-semibold py-2.5 shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)]"
                isLoading={isLoading}
                rightIcon={<ArrowRight className="w-4 h-4" />}
              >
                Sign In
              </Button>
            </form>
          ) : (
            <form onSubmit={handleRegisterSubmit(onRegister)} className="space-y-4">
              <Input
                label="Display Username / Full Name"
                type="text"
                placeholder="Priyanshu Sharma"
                leftIcon={<UserIcon className="w-4 h-4" />}
                error={regErrors.fullName?.message}
                {...regRegister('fullName')}
              />
              <Input
                label="Email Address"
                type="email"
                placeholder="candidate@example.com"
                leftIcon={<Mail className="w-4 h-4" />}
                error={regErrors.email?.message}
                {...regRegister('email')}
              />
              <Input
                label="Password"
                type="password"
                placeholder="At least 8 characters"
                leftIcon={<Lock className="w-4 h-4" />}
                error={regErrors.password?.message}
                {...regRegister('password')}
              />

              <Button
                type="submit"
                variant="primary"
                className="w-full mt-2 text-sm sm:text-base font-semibold py-2.5 shadow-teal-glow dark:shadow-[0_0_20px_rgba(0,220,130,0.35)]"
                isLoading={isLoading}
                rightIcon={<ArrowRight className="w-4 h-4" />}
              >
                Create Account
              </Button>
            </form>
          )}

          {/* Divider */}
          <div className="relative my-6">
            <div className="absolute inset-0 flex items-center">
              <div className="w-full border-t border-coolGray-border dark:border-white/[0.08]" />
            </div>
            <div className="relative flex justify-center">
              <span className="px-3 bg-white dark:bg-[#0A0A0A] text-mutedSlate dark:text-[#A1A1AA] uppercase font-semibold text-xs sm:text-[13px] tracking-wider">
                Or Try Instantly
              </span>
            </div>
          </div>

          {/* Guest Mode Option with Username Prompt */}
          <div className="space-y-3">
            <div>
              <label className="block text-xs font-semibold text-charcoal dark:text-white mb-1.5 text-left">
                Your Preferred Display Name
              </label>
              <Input
                placeholder="e.g. Priyanshu (or leave blank for Candidate)"
                value={guestName}
                onChange={(e) => setGuestName(e.target.value)}
                leftIcon={<UserIcon className="w-4 h-4" />}
              />
            </div>
            <Button
              type="button"
              variant="outline"
              className="w-full text-sm sm:text-[15px] font-semibold py-2.5"
              onClick={handleGuest}
              disabled={isLoading}
            >
              Continue as Guest
            </Button>
            <p className="text-xs sm:text-[13px] text-mutedSlate dark:text-[#A1A1AA] text-center leading-relaxed">
              We never show your email address as your name. Guest access enables all mock interview features.
            </p>
          </div>
        </Card>

        {/* Account benefits callout */}
        <div className="mt-6 p-4 rounded-card bg-surface-subtle/70 dark:bg-[#0A0A0A] border border-coolGray-border dark:border-white/[0.08] text-left space-y-2.5">
          <div className="flex items-center gap-2 text-sm sm:text-[15px] font-bold text-navy dark:text-white">
            <ShieldCheck className="w-4 h-4 text-teal dark:text-[#00DC82]" />
            <span>Why register an account?</span>
          </div>
          <ul className="text-xs sm:text-sm md:text-[14px] text-mutedSlate dark:text-[#A1A1AA] space-y-2">
            <li className="flex items-center gap-2">
              <Check className="w-3.5 h-3.5 text-status-success dark:text-[#00DC82] shrink-0" />
              <span>Persist customized candidate profile & extracted resume data</span>
            </li>
            <li className="flex items-center gap-2">
              <Check className="w-3.5 h-3.5 text-status-success dark:text-[#00DC82] shrink-0" />
              <span>Compare interview performance and skill metrics over time</span>
            </li>
            <li className="flex items-center gap-2">
              <Check className="w-3.5 h-3.5 text-status-success dark:text-[#00DC82] shrink-0" />
              <span>Download and export verifiable PDF interview performance roadmaps</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  );
};
