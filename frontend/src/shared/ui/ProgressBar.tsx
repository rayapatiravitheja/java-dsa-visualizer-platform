import { cn } from '@/lib/utils';

export interface ProgressBarProps {
  value: number;
  label: string;
  showValue?: boolean;
  className?: string;
}

export function ProgressBar({ value, label, showValue = true, className }: ProgressBarProps) {
  const clamped = Math.max(0, Math.min(100, Math.round(value)));
  return (
    <div className={cn('space-y-1', className)}>
      <div className="flex items-center justify-between text-xs">
        <span className="text-[var(--muted-foreground)]">{label}</span>
        {showValue ? <span className="font-medium tabular-nums">{clamped}%</span> : null}
      </div>
      <div
        role="progressbar"
        aria-label={label}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={clamped}
        className="h-2 w-full overflow-hidden rounded-full bg-[var(--muted)]"
      >
        <div
          className="h-full rounded-full bg-[var(--primary)] transition-all"
          style={{ width: `${clamped}%` }}
        />
      </div>
    </div>
  );
}
