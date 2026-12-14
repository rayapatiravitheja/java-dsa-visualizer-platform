import { useEffect, useRef, useState } from 'react';
import { Check, Copy } from 'lucide-react';
import { Button } from '@/shared/ui/Button';
import { cn } from '@/lib/utils';

export interface CodeBlockProps {
  code: string;
  activeLine?: number;
  title?: string;
  className?: string;
  bodyClassName?: string;
}

export function CodeBlock({
  code,
  activeLine,
  title = 'Java 21',
  className,
  bodyClassName,
}: CodeBlockProps) {
  const [copied, setCopied] = useState(false);
  const linesContainerRef = useRef<HTMLDivElement | null>(null);
  const lines = code.split('\n');

  useEffect(() => {
    if (!activeLine || !linesContainerRef.current) {
      return;
    }
    const row = linesContainerRef.current.querySelector<HTMLElement>(`[data-line="${activeLine}"]`);
    if (row && typeof row.scrollIntoView === 'function') {
      row.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
    }
  }, [activeLine]);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(code);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {
      // Clipboard may be unavailable in restricted contexts
    }
  };

  return (
    <div
      className={cn(
        'overflow-hidden rounded-lg border border-[var(--border)] bg-[var(--card)]',
        className,
      )}
    >
      <div className="flex items-center justify-between border-b border-[var(--border)] bg-[var(--muted)] px-3 py-1.5 text-xs">
        <div className="flex items-center gap-2">
          <span className="font-mono font-medium text-[var(--muted-foreground)]">{title}</span>
          {typeof activeLine === 'number' && activeLine > 0 ? (
            <span className="rounded bg-amber-200/70 px-1.5 py-0.5 font-mono text-[11px] font-semibold text-amber-950 tabular-nums dark:bg-amber-500/25 dark:text-amber-200">
              Line {activeLine}
            </span>
          ) : null}
        </div>
        <Button variant="ghost" size="sm" onClick={handleCopy} aria-label="Copy Java code">
          {copied ? (
            <Check className="h-3.5 w-3.5 text-[var(--success)]" />
          ) : (
            <Copy className="h-3.5 w-3.5" />
          )}
          <span>{copied ? 'Copied' : 'Copy'}</span>
        </Button>
      </div>
      <div
        ref={linesContainerRef}
        className={cn('overflow-x-auto p-2 font-mono text-xs leading-6', bodyClassName)}
      >
        {lines.map((line, index) => {
          const lineNumber = index + 1;
          const isActive = activeLine === lineNumber;
          return (
            <div
              key={lineNumber}
              data-line={lineNumber}
              data-active={isActive ? 'true' : undefined}
              className={cn(
                'flex rounded px-2',
                isActive && 'bg-amber-200/60 font-medium dark:bg-amber-500/20',
              )}
            >
              <span className="mr-4 w-6 shrink-0 select-none text-right text-[var(--muted-foreground)] tabular-nums">
                {lineNumber}
              </span>
              <span className="whitespace-pre">{line || ' '}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
