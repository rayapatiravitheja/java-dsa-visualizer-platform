import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

export interface ArrayBarRendererProps {
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
  variables?: Record<string, unknown>;
}

function extractNumberArray(snapshot: Record<string, unknown>): number[] {
  const raw = snapshot.array ?? snapshot.items ?? snapshot.heap;
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((v): v is number => typeof v === 'number');
}

function extractIndexSet(raw: unknown): Set<number> {
  if (!Array.isArray(raw)) {
    return new Set();
  }
  return new Set(raw.filter((v): v is number => typeof v === 'number'));
}

const POINTER_KEYS = ['i', 'j', 'left', 'mid', 'right', 'minIdx', 'foundIndex'] as const;

export function ArrayBarRenderer({ snapshot, operationType, variables }: ArrayBarRendererProps) {
  const numbers = extractNumberArray(snapshot);
  const activeIndices = extractIndexSet(snapshot.activeIndices);
  const sortedIndices = extractIndexSet(snapshot.sortedIndices);
  const pivotIndex = typeof snapshot.pivotIndex === 'number' ? snapshot.pivotIndex : null;
  const maxAbs = Math.max(1, ...numbers.map((n) => Math.abs(n)));

  const pointersByIndex = new Map<number, string[]>();
  if (variables) {
    for (const key of POINTER_KEYS) {
      const val = variables[key];
      if (typeof val === 'number' && Number.isInteger(val) && val >= 0 && val < numbers.length) {
        const list = pointersByIndex.get(val) ?? [];
        list.push(`${key}=${val}`);
        pointersByIndex.set(val, list);
      }
    }
  }

  return (
    <div data-testid="array-bar-renderer" className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5 text-xs">
          {operationType === 'FOUND' ? (
            <Badge variant="success">Target Found</Badge>
          ) : operationType === 'NOT_FOUND' ? (
            <Badge variant="warning">Target Not Found</Badge>
          ) : operationType === 'SWAP' ? (
            <Badge variant="destructive">Swap</Badge>
          ) : null}
          {pivotIndex !== null ? <Badge variant="accent">pivot: [{pivotIndex}]</Badge> : null}
        </div>
        <div className="flex flex-wrap items-center gap-3 text-[11px] text-[var(--muted-foreground)]">
          <span className="inline-flex items-center gap-1">
            <span className="h-2.5 w-2.5 rounded-xs bg-[var(--viz-default)]" aria-hidden="true" />
            Default
          </span>
          <span className="inline-flex items-center gap-1">
            <span className="h-2.5 w-2.5 rounded-xs bg-[var(--viz-compare)]" aria-hidden="true" />
            Compare
          </span>
          <span className="inline-flex items-center gap-1">
            <span className="h-2.5 w-2.5 rounded-xs bg-[var(--viz-swap)]" aria-hidden="true" />
            Swap
          </span>
          <span className="inline-flex items-center gap-1">
            <span className="h-2.5 w-2.5 rounded-xs bg-[var(--viz-pivot)]" aria-hidden="true" />
            Pivot / Key
          </span>
          <span className="inline-flex items-center gap-1">
            <span className="h-2.5 w-2.5 rounded-xs bg-[var(--viz-sorted)]" aria-hidden="true" />
            Sorted / Found
          </span>
        </div>
      </div>

      <div className="flex min-h-[240px] items-end justify-center gap-2 overflow-x-auto rounded-lg bg-[var(--muted)] px-4 pt-6 pb-3">
        {numbers.length === 0 ? (
          <p className="self-center text-sm text-[var(--muted-foreground)]">
            No array elements in trace state.
          </p>
        ) : (
          numbers.map((val, idx) => {
            const isSorted = sortedIndices.has(idx);
            const isActive = activeIndices.has(idx);
            const isPivot = pivotIndex === idx;
            const isSwap = isActive && operationType === 'SWAP';

            const bg = isSorted
              ? 'var(--viz-sorted)'
              : isSwap
                ? 'var(--viz-swap)'
                : isActive
                  ? 'var(--viz-compare)'
                  : isPivot
                    ? 'var(--viz-pivot)'
                    : 'var(--viz-default)';

            const heightPx = Math.max(26, Math.round((Math.abs(val) / maxAbs) * 145));
            const pointers = pointersByIndex.get(idx) ?? [];
            const outlineClass = isSwap
              ? 'outline-2 outline-dashed outline-[var(--viz-swap)] outline-offset-2'
              : isActive
                ? 'outline-2 outline-dashed outline-[var(--viz-compare)] outline-offset-2'
                : 'border border-[var(--border)]';

            return (
              <div
                key={idx}
                className="flex min-w-[28px] max-w-[48px] flex-1 flex-col items-center gap-1"
              >
                <div className="flex min-h-[18px] flex-wrap justify-center gap-0.5">
                  {isPivot ? (
                    <span className="rounded bg-[var(--viz-pivot)] px-1 py-0.5 text-[10px] font-semibold text-white">
                      pivot
                    </span>
                  ) : null}
                  {pointers.map((ptr) => (
                    <span
                      key={ptr}
                      className="rounded bg-[var(--card)] px-1 py-0.5 font-mono text-[10px] font-semibold text-[var(--foreground)] ring-1 ring-[var(--border)] tabular-nums"
                    >
                      {ptr}
                    </span>
                  ))}
                </div>

                <span className="text-xs font-semibold tabular-nums">
                  {val}
                  {isSorted ? ' ✓' : ''}
                </span>

                <div
                  className={`w-full rounded-t-md transition-all duration-200 motion-reduce:transition-none ${outlineClass}`}
                  style={{ height: `${heightPx}px`, backgroundColor: bg }}
                  aria-label={`Index ${idx}: value ${val}`}
                />

                <span className="font-mono text-[11px] text-[var(--muted-foreground)] tabular-nums">
                  [{idx}]
                </span>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
