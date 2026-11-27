import React, { forwardRef } from 'react';

export interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  error?: string;
  helperText?: string;
  leftIcon?: React.ReactNode;
  rightIcon?: React.ReactNode;
}

export const Input = forwardRef<HTMLInputElement, InputProps>(({
  label,
  error,
  helperText,
  leftIcon,
  rightIcon,
  className = '',
  id,
  ...props
}, ref) => {
  const inputId = id || (label ? label.toLowerCase().replace(/\s+/g, '-') : undefined);

  return (
    <div className="w-full space-y-1.5 text-left">
      {label && (
        <label htmlFor={inputId} className="block text-sm font-semibold text-charcoal dark:text-white">
          {label}
        </label>
      )}
      <div className="relative rounded-btn">
        {leftIcon && (
          <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-mutedSlate dark:text-[#A1A1AA]">
            {leftIcon}
          </div>
        )}
        <input
          id={inputId}
          ref={ref}
          aria-invalid={!!error}
          aria-describedby={
            error ? `${inputId}-error` : helperText ? `${inputId}-helper` : undefined
          }
          className={`w-full rounded-btn border text-sm sm:text-base transition-colors duration-150 py-2.5 sm:py-3
            ${leftIcon ? 'pl-10' : 'pl-4'} 
            ${rightIcon ? 'pr-10' : 'pr-4'}
            ${error 
              ? 'border-status-error text-status-error focus:ring-1 focus:ring-status-error focus:border-status-error dark:bg-[#1a0e10]' 
              : 'border-coolGray-border dark:border-white/[0.1] bg-white dark:bg-[#0F0F0F] text-charcoal dark:text-white focus:border-teal dark:focus:border-[#00DC82] focus:ring-2 focus:ring-teal/20 dark:focus:ring-[#00DC82]/30'
            }
            placeholder:text-mutedSlate/60 dark:placeholder:text-[#71717A] outline-none ${className}`}
          {...props}
        />
        {rightIcon && (
          <div className="absolute inset-y-0 right-0 pr-3.5 flex items-center pointer-events-none text-mutedSlate dark:text-[#A1A1AA]">
            {rightIcon}
          </div>
        )}
      </div>
      {error && (
        <p id={`${inputId}-error`} role="alert" className="text-xs sm:text-sm text-status-error font-medium">{error}</p>
      )}
      {helperText && !error && (
        <p id={`${inputId}-helper`} className="text-xs text-mutedSlate dark:text-[#A1A1AA]">{helperText}</p>
      )}
    </div>
  );
});

Input.displayName = 'Input';
