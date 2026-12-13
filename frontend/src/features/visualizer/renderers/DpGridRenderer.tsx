import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

export interface DpGridRendererProps {
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
}

function parseGrid(raw: unknown): number[][] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw
    .filter((row): row is unknown[] => Array.isArray(row))
    .map((row) => row.map((cell) => (typeof cell === 'number' ? cell : 0)));
}

function parseLabels(raw: unknown): string[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.map((item) => String(item));
}

function parseCell(raw: unknown): [number, number] | null {
  if (
    Array.isArray(raw) &&
    raw.length === 2 &&
    typeof raw[0] === 'number' &&
    typeof raw[1] === 'number'
  ) {
    return [raw[0], raw[1]];
  }
  return null;
}

function parseCellKeySet(raw: unknown): Set<string> {
  if (!Array.isArray(raw)) {
    return new Set();
  }
  const set = new Set<string>();
  for (const item of raw) {
    const cell = parseCell(item);
    if (cell) {
      set.add(`${cell[0]},${cell[1]}`);
    }
  }
  return set;
}

function modeBadgeVariant(mode: string): 'primary' | 'accent' | 'success' | 'outline' {
  if (mode === 'DONE') {
    return 'success';
  }
  if (mode === 'RECONSTRUCT') {
    return 'accent';
  }
  if (mode === 'FILL') {
    return 'primary';
  }
  return 'outline';
}

export function DpGridRenderer({ snapshot, operationType }: DpGridRendererProps) {
  const grid = parseGrid(snapshot.grid);
  const rowLabels = parseLabels(snapshot.rowLabels);
  const colLabels = parseLabels(snapshot.colLabels);
  const activeCell = parseCell(snapshot.activeCell);
  const dependencySet = parseCellKeySet(snapshot.dependencyCells);
  const highlightedSet = parseCellKeySet(snapshot.highlightedCells);
  const mode = typeof snapshot.mode === 'string' && snapshot.mode ? snapshot.mode : 'FILL';

  return (
    <div data-testid="dp-grid-renderer" className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5 text-xs">
          <Badge variant={modeBadgeVariant(mode)}>Mode: {mode}</Badge>
          {activeCell ? (
            <Badge variant="outline" className="font-mono">
              dp[{activeCell[0]}][{activeCell[1]}]
            </Badge>
          ) : null}
          {operationType === 'DONE' ? <Badge variant="success">Complete</Badge> : null}
        </div>

        <div className="flex flex-wrap items-center gap-3 text-[11px] text-[var(--muted-foreground)]">
          <span className="inline-flex items-center gap-1">
            <span
              className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-compare)] bg-[var(--viz-compare)]/30"
              aria-hidden="true"
            />
            Active
          </span>
          <span className="inline-flex items-center gap-1">
            <span
              className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-visited)] bg-[var(--viz-visited)]/30"
              aria-hidden="true"
            />
            Dependency
          </span>
          <span className="inline-flex items-center gap-1">
            <span
              className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-sorted)] bg-[var(--viz-sorted)]/30"
              aria-hidden="true"
            />
            Path
          </span>
        </div>
      </div>

      <div className="overflow-x-auto rounded-lg bg-[var(--muted)] p-3">
        {grid.length === 0 ? (
          <div className="flex min-h-[200px] items-center justify-center text-sm text-[var(--muted-foreground)]">
            No DP table in trace state.
          </div>
        ) : (
          <table
            aria-label="Dynamic Programming table"
            className="mx-auto border-collapse font-mono text-xs tabular-nums"
          >
            <thead>
              <tr>
                <th
                  scope="col"
                  className="border border-[var(--border)] bg-[var(--card)] px-2.5 py-1.5 text-left text-[11px] font-semibold text-[var(--muted-foreground)]"
                >
                  i \ j
                </th>
                {grid[0].map((_, cIdx) => (
                  <th
                    key={cIdx}
                    scope="col"
                    className="min-w-[38px] border border-[var(--border)] bg-[var(--card)] px-2.5 py-1.5 text-center font-semibold text-[var(--foreground)]"
                  >
                    {colLabels[cIdx] ?? String(cIdx)}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {grid.map((row, rIdx) => (
                <tr key={rIdx}>
                  <th
                    scope="row"
                    className="border border-[var(--border)] bg-[var(--card)] px-2.5 py-1.5 text-left font-semibold whitespace-nowrap text-[var(--foreground)]"
                  >
                    {rowLabels[rIdx] ?? String(rIdx)}
                  </th>
                  {row.map((val, cIdx) => {
                    const key = `${rIdx},${cIdx}`;
                    const isActive =
                      activeCell !== null && activeCell[0] === rIdx && activeCell[1] === cIdx;
                    const isDependency = dependencySet.has(key);
                    const isHighlighted = highlightedSet.has(key);

                    let cellClass = 'bg-[var(--card)] text-[var(--foreground)]';
                    let cellState = 'default';
                    if (isActive && isHighlighted) {
                      cellClass =
                        'bg-[var(--viz-sorted)]/25 font-bold text-[var(--foreground)] ring-2 ring-inset ring-[var(--viz-compare)]';
                      cellState = 'active';
                    } else if (isActive) {
                      cellClass =
                        'bg-[var(--viz-compare)]/25 font-bold text-[var(--foreground)] ring-2 ring-inset ring-[var(--viz-compare)]';
                      cellState = 'active';
                    } else if (isHighlighted) {
                      cellClass =
                        'bg-[var(--viz-sorted)]/25 font-semibold text-[var(--foreground)]';
                      cellState = 'highlighted';
                    } else if (isDependency) {
                      cellClass =
                        'bg-[var(--viz-visited)]/20 font-semibold text-[var(--foreground)]';
                      cellState = 'dependency';
                    }

                    return (
                      <td
                        key={cIdx}
                        data-cell-state={cellState}
                        aria-current={isActive ? 'true' : undefined}
                        className={`border border-[var(--border)] px-2.5 py-1.5 text-center transition-colors duration-150 motion-reduce:transition-none ${cellClass}`}
                      >
                        {val}
                      </td>
                    );
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
