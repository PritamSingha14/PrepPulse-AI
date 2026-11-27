import React from 'react';

export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  hoverable?: boolean;
  selected?: boolean;
  padding?: 'none' | 'sm' | 'md' | 'lg';
}

export const Card: React.FC<CardProps> = ({
  children,
  hoverable = false,
  selected = false,
  padding = 'md',
  className = '',
  ...props
}) => {
  const paddingClasses = {
    none: 'p-0',
    sm: 'p-4',
    md: 'p-6',
    lg: 'p-8',
  };

  const interactiveClasses = hoverable
    ? 'transition-all duration-200 hover:-translate-y-0.5 hover:shadow-soft-md hover:border-coolGray-borderHover hover:dark:border-[#00DC82]/40 hover:dark:shadow-[0_0_25px_rgba(0,220,130,0.15)] cursor-pointer'
    : '';

  const selectedClasses = selected
    ? 'ring-2 ring-teal dark:ring-[#00DC82] border-teal dark:border-[#00DC82] bg-teal-subtle/30 dark:bg-[#00DC82]/10 shadow-soft-sm'
    : 'border-coolGray-border dark:border-white/[0.08] bg-surface-card dark:bg-[#0A0A0A] shadow-soft-xs dark:shadow-[0_4px_24px_rgba(0,0,0,0.6)]';

  return (
    <div
      className={`rounded-card border ${paddingClasses[padding]} ${selectedClasses} ${interactiveClasses} ${className}`}
      {...props}
    >
      {children}
    </div>
  );
};
