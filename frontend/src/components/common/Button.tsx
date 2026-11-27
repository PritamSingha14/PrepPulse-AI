import React from 'react';
import { Loader2 } from 'lucide-react';

export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'outline' | 'ghost' | 'danger';
  size?: 'sm' | 'md' | 'lg';
  isLoading?: boolean;
  leftIcon?: React.ReactNode;
  rightIcon?: React.ReactNode;
}

export const Button: React.FC<ButtonProps> = ({
  children,
  variant = 'primary',
  size = 'md',
  isLoading = false,
  leftIcon,
  rightIcon,
  className = '',
  disabled,
  ...props
}) => {
  const baseClasses = "inline-flex items-center justify-center font-semibold rounded-btn transition-all duration-150 focus:outline-none focus-visible:ring-2 focus-visible:ring-teal dark:focus-visible:ring-[#00DC82] focus-visible:ring-offset-2 dark:focus-visible:ring-offset-[#000000] disabled:opacity-50 disabled:cursor-not-allowed select-none cursor-pointer active:scale-[0.98]";

  const sizeClasses = {
    sm: "text-[13px] sm:text-[14px] px-3.5 py-1.5 gap-2 min-h-[38px]",
    md: "text-[14px] sm:text-[15px] px-5 py-2.5 gap-2.5 min-h-[44px]",
    lg: "text-[15px] sm:text-[16px] px-7 py-3 gap-3 min-h-[50px]",
  };

  const variantClasses = {
    // Nuxt-inspired vibrant emerald button in dark mode with bold black text
    primary: "bg-teal text-white hover:bg-teal-hover hover:shadow-teal-glow focus-visible:ring-teal active:bg-teal-dark font-semibold shadow-soft-xs dark:bg-[#00DC82] dark:hover:bg-[#10B981] dark:text-[#000000] dark:font-bold dark:shadow-[0_0_20px_rgba(0,220,130,0.35)] dark:hover:shadow-[0_0_28px_rgba(0,220,130,0.5)]",
    secondary: "bg-navy dark:bg-[#121212] text-white hover:bg-navy-light dark:hover:bg-[#1A1A1A] dark:border dark:border-white/[0.1] dark:hover:border-[#00DC82]/40 focus-visible:ring-navy shadow-soft-sm",
    // Nuxt-inspired translucent pill button in dark mode
    outline: "border border-coolGray-border dark:border-white/[0.12] bg-white dark:bg-white/[0.04] text-charcoal dark:text-white hover:bg-surface-subtle hover:dark:bg-white/[0.08] hover:border-coolGray-borderHover hover:dark:border-[#00DC82]/40 focus-visible:ring-teal shadow-soft-xs",
    ghost: "bg-transparent text-mutedSlate dark:text-[#A1A1AA] hover:text-charcoal hover:dark:text-[#00DC82] hover:bg-surface-subtle hover:dark:bg-white/[0.04] focus-visible:ring-teal",
    danger: "bg-status-error text-white hover:opacity-90 focus-visible:ring-status-error shadow-soft-xs",
  };

  return (
    <button
      className={`${baseClasses} ${sizeClasses[size]} ${variantClasses[variant]} ${className}`}
      disabled={disabled || isLoading}
      aria-busy={isLoading}
      {...props}
    >
      {isLoading ? (
        <Loader2 className="w-4 h-4 animate-spin text-current" />
      ) : (
        leftIcon && <span className="inline-flex shrink-0">{leftIcon}</span>
      )}
      <span>{children}</span>
      {!isLoading && rightIcon && <span className="inline-flex shrink-0">{rightIcon}</span>}
    </button>
  );
};
