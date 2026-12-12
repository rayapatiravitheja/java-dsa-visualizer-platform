import type { HTMLAttributes } from 'react';
import { cva, type VariantProps } from 'class-variance-authority';
import { cn } from '@/lib/utils';

const badgeVariants = cva(
  'inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-medium tabular-nums',
  {
    variants: {
      variant: {
        default: 'bg-[var(--muted)] text-[var(--foreground)]',
        primary: 'bg-blue-100 text-blue-800 dark:bg-blue-950 dark:text-blue-200',
        accent: 'bg-indigo-100 text-indigo-800 dark:bg-indigo-950 dark:text-indigo-200',
        success: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-200',
        warning: 'bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-200',
        destructive: 'bg-red-100 text-red-800 dark:bg-red-950 dark:text-red-200',
        outline: 'border border-[var(--border)] text-[var(--muted-foreground)]',
      },
    },
    defaultVariants: {
      variant: 'default',
    },
  },
);

export interface BadgeProps
  extends HTMLAttributes<HTMLSpanElement>, VariantProps<typeof badgeVariants> {}

export function Badge({ className, variant, ...props }: BadgeProps) {
  return <span className={cn(badgeVariants({ variant, className }))} {...props} />;
}
