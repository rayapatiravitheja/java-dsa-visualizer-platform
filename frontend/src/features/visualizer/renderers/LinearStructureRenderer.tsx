import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

export interface LinearStructureRendererProps {
  slug: string;
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
}

function extractItems(snapshot: Record<string, unknown>): number[] {
  const raw = snapshot.items ?? snapshot.array;
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((v): v is number => typeof v === 'number');
}

export function LinearStructureRenderer({
  slug,
  snapshot,
  operationType,
}: LinearStructureRendererProps) {
  const items = extractItems(snapshot);
  const topIndex = typeof snapshot.top === 'number' ? snapshot.top : items.length - 1;
  const activeIndex =
    typeof snapshot.activeIndex === 'number'
      ? snapshot.activeIndex
      : operationType === 'ENQUEUE' && slug === 'stack'
        ? items.length - 1
        : operationType === 'ENQUEUE' && slug === 'queue'
          ? items.length - 1
          : null;

  if (slug === 'stack') {
    const reversed = items.map((val, idx) => ({ val, idx })).reverse();
    return (
      <div
        data-testid="linear-stack-renderer"
        className="flex min-h-[240px] flex-col items-center justify-end rounded-lg bg-[var(--muted)] p-5"
      >
        <p className="mb-3 text-xs font-medium text-[var(--muted-foreground)]">
          LIFO Stack (push/pop at top)
        </p>
        <div className="flex w-52 flex-col gap-1.5 rounded-b-lg border-x-2 border-b-2 border-[var(--border)] bg-[var(--card)]/70 p-3">
          {reversed.length === 0 ? (
            <p className="py-6 text-center font-mono text-xs text-[var(--muted-foreground)]">
              TOP = -1 (Empty)
            </p>
          ) : (
            reversed.map(({ val, idx }) => {
              const isTop = idx === topIndex;
              const isHighlighted = idx === activeIndex || isTop;
              return (
                <div
                  key={`${idx}-${val}`}
                  className={`flex items-center justify-between rounded-md border px-3 py-2 font-mono text-sm transition-all duration-200 motion-reduce:transition-none tabular-nums ${
                    isHighlighted
                      ? 'border-[var(--viz-compare)] bg-[var(--viz-compare)]/15 font-semibold'
                      : 'border-[var(--border)] bg-[var(--card)]'
                  }`}
                >
                  <span className="text-xs text-[var(--muted-foreground)]">[{idx}]</span>
                  <span>{val}</span>
                  <span className="min-w-[40px] text-right">
                    {isTop ? <Badge variant="primary">TOP</Badge> : null}
                  </span>
                </div>
              );
            })
          )}
        </div>
      </div>
    );
  }

  if (slug === 'queue') {
    return (
      <div
        data-testid="linear-queue-renderer"
        className="flex min-h-[240px] flex-col items-center justify-center gap-4 rounded-lg bg-[var(--muted)] p-5"
      >
        <div className="flex items-center gap-3 text-xs text-[var(--muted-foreground)]">
          <span>← Dequeue Front</span>
          <span>|</span>
          <span>Enqueue Rear ←</span>
        </div>
        {items.length === 0 ? (
          <p className="font-mono text-xs text-[var(--muted-foreground)]">Queue is empty</p>
        ) : (
          <div className="flex max-w-full flex-wrap items-center justify-center gap-2">
            {items.map((val, idx) => {
              const isFront = idx === 0;
              const isRear = idx === items.length - 1;
              const isHighlighted = idx === activeIndex;
              return (
                <div key={`${idx}-${val}`} className="flex flex-col items-center gap-1">
                  <div className="flex min-h-[20px] gap-1">
                    {isFront ? <Badge variant="accent">FRONT</Badge> : null}
                    {isRear ? <Badge variant="primary">REAR</Badge> : null}
                  </div>
                  <div
                    className={`flex h-14 w-16 flex-col items-center justify-center rounded-md border font-mono transition-all duration-200 motion-reduce:transition-none tabular-nums ${
                      isHighlighted
                        ? 'border-[var(--viz-compare)] bg-[var(--viz-compare)]/15 font-bold'
                        : isFront
                          ? 'border-[var(--viz-visited)] bg-[var(--card)]'
                          : 'border-[var(--border)] bg-[var(--card)]'
                    }`}
                  >
                    <span className="text-sm font-semibold">{val}</span>
                    <span className="text-[10px] text-[var(--muted-foreground)]">[{idx}]</span>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    );
  }

  return (
    <div
      data-testid="linear-linked-list-renderer"
      className="flex min-h-[240px] flex-col items-center justify-center gap-4 rounded-lg bg-[var(--muted)] p-5"
    >
      <p className="text-xs font-medium text-[var(--muted-foreground)]">
        Singly Linked List Nodes (data | next)
      </p>
      {items.length === 0 ? (
        <div className="flex items-center gap-2 font-mono text-xs text-[var(--muted-foreground)]">
          <Badge variant="primary">HEAD</Badge>
          <span>→</span>
          <span className="rounded border border-dashed border-[var(--border)] px-2 py-1">
            null
          </span>
        </div>
      ) : (
        <div className="flex max-w-full flex-wrap items-center justify-center gap-2">
          {items.map((val, idx) => {
            const isHead = idx === 0;
            const isTail = idx === items.length - 1;
            const isActive = idx === activeIndex;
            return (
              <div key={`${idx}-${val}`} className="flex items-center gap-2">
                <div className="flex flex-col items-center gap-1">
                  <div className="flex min-h-[20px] gap-1">
                    {isHead ? <Badge variant="primary">HEAD</Badge> : null}
                    {isTail ? <Badge variant="success">TAIL</Badge> : null}
                  </div>
                  <div
                    className={`flex overflow-hidden rounded-md border font-mono text-sm transition-all duration-200 motion-reduce:transition-none tabular-nums ${
                      isActive
                        ? 'border-2 border-[var(--viz-compare)] bg-[var(--viz-compare)]/15'
                        : 'border-[var(--border)] bg-[var(--card)]'
                    }`}
                  >
                    <span className="px-3 py-2 font-semibold">{val}</span>
                    <span className="border-l border-[var(--border)] bg-[var(--muted)]/60 px-2 py-2 text-xs text-[var(--muted-foreground)]">
                      next
                    </span>
                  </div>
                </div>
                <span aria-hidden="true" className="mt-5 font-mono text-sm text-[var(--primary)]">
                  →
                </span>
              </div>
            );
          })}
          <span className="mt-5 rounded border border-dashed border-[var(--border)] bg-[var(--card)] px-2.5 py-2 font-mono text-xs text-[var(--muted-foreground)]">
            null
          </span>
        </div>
      )}
    </div>
  );
}
