import React from 'react';

export interface BadgeProps {
  children: React.ReactNode;
  variant?: 'teal' | 'navy' | 'slate' | 'purple' | 'cyan' | 'success' | 'warning' | 'error' | 'outline';
  size?: 'sm' | 'md';
  className?: string;
}

export const Badge: React.FC<BadgeProps> = ({
  children,
  variant = 'slate',
  size = 'md',
  className = '',
}) => {
  const sizeClasses = {
    sm: 'text-[12px] px-2.5 py-0.5 font-semibold',
    md: 'text-[13px] px-3 py-1 font-semibold tracking-wide',
  };

  const variantClasses = {
    teal: 'bg-teal-light text-teal-dark border border-teal/20 dark:bg-[#00DC82]/10 dark:text-[#00DC82] dark:border-[#00DC82]/30',
    navy: 'bg-navy/10 text-navy border border-navy/20 dark:bg-[#121212] dark:text-[#A1A1AA] dark:border-white/[0.1]',
    slate: 'bg-surface-subtle text-mutedSlate border border-coolGray-border dark:bg-[#0F0F0F] dark:text-[#A1A1AA] dark:border-white/[0.08]',
    purple: 'bg-purple-light text-purple-dark border border-purple/20 dark:bg-purple-950/50 dark:text-purple-300 dark:border-purple-800/40',
    cyan: 'bg-cyan-light text-cyan-dark border border-cyan/20 dark:bg-cyan-950/50 dark:text-cyan-300 dark:border-cyan-800/40',
    success: 'bg-status-success-bg text-status-success border border-status-success/20 dark:bg-[#00DC82]/10 dark:text-[#00DC82] dark:border-[#00DC82]/30',
    warning: 'bg-status-warning-bg text-amber-700 border border-status-warning/20 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800/50',
    error: 'bg-status-error-bg text-status-error border border-status-error/20 dark:bg-rose-950/40 dark:text-rose-300 dark:border-rose-800/50',
    outline: 'bg-transparent text-charcoal border border-coolGray-border dark:text-white dark:border-white/[0.12]',
  };

  return (
    <span className={`inline-flex items-center rounded-full ${sizeClasses[size]} ${variantClasses[variant]} ${className}`}>
      {children}
    </span>
  );
};
