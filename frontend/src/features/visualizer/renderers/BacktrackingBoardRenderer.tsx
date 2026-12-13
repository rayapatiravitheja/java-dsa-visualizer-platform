import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

export interface BacktrackingBoardRendererProps {
  slug?: string;
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
}

function parseBoard(raw: unknown): number[][] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw
    .filter((row): row is unknown[] => Array.isArray(row))
    .map((row) => row.map((cell) => (typeof cell === 'number' ? cell : 0)));
}

function parseCoordSet(raw: unknown): Set<string> {
  if (!Array.isArray(raw)) {
    return new Set();
  }
  const set = new Set<string>();
  for (const item of raw) {
    if (
      Array.isArray(item) &&
      item.length === 2 &&
      typeof item[0] === 'number' &&
      typeof item[1] === 'number'
    ) {
      set.add(`${item[0]},${item[1]}`);
    }
  }
  return set;
}

function parseNumberArray(raw: unknown): number[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((v): v is number => typeof v === 'number');
}

function parseBooleanArray(raw: unknown): boolean[] | null {
  if (!Array.isArray(raw)) {
    return null;
  }
  return raw.map((v) => Boolean(v));
}

function parseSolutionsList(raw: unknown): number[][] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw
    .filter((item): item is unknown[] => Array.isArray(item))
    .map((item) => item.filter((v): v is number => typeof v === 'number'));
}

function actionVariant(action: string): 'primary' | 'success' | 'warning' | 'accent' | 'outline' {
  if (action === 'RECORD' || action === 'DONE') {
    return 'success';
  }
  if (action === 'BACKTRACK' || action === 'EXCLUDE') {
    return 'warning';
  }
  if (action === 'INCLUDE' || action === 'CHOOSE') {
    return 'primary';
  }
  return 'outline';
}

export function BacktrackingBoardRenderer({
  slug,
  snapshot,
  operationType,
}: BacktrackingBoardRendererProps) {
  const isBoardMode = Array.isArray(snapshot.board);

  if (isBoardMode) {
    const board = parseBoard(snapshot.board);
    const n = board.length;
    const activeRow = typeof snapshot.row === 'number' ? snapshot.row : -1;
    const activeCol = typeof snapshot.col === 'number' ? snapshot.col : -1;
    const conflictSet = parseCoordSet(snapshot.conflicts);
    const solutionsCount =
      typeof snapshot.solutionsCount === 'number' ? snapshot.solutionsCount : 0;

    return (
      <div data-testid="backtracking-renderer" className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-1.5 text-xs">
            <Badge variant={solutionsCount > 0 ? 'success' : 'outline'}>
              Solutions: {solutionsCount}
            </Badge>
            {activeRow >= 0 && activeCol >= 0 ? (
              <Badge variant="primary" className="font-mono">
                Square: ({activeRow}, {activeCol})
              </Badge>
            ) : null}
            {conflictSet.size > 0 ? (
              <Badge variant="destructive">Conflicts: {conflictSet.size}</Badge>
            ) : null}
            {operationType === 'FOUND' ? <Badge variant="success">Solution Found</Badge> : null}
          </div>

          <div className="flex flex-wrap items-center gap-3 text-[11px] text-[var(--muted-foreground)]">
            <span className="inline-flex items-center gap-1">
              <span
                className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-compare)] bg-[var(--viz-compare)]/30"
                aria-hidden="true"
              />
              Current
            </span>
            <span className="inline-flex items-center gap-1">
              <span
                className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-swap)] bg-[var(--viz-swap)]/30"
                aria-hidden="true"
              />
              Conflict
            </span>
          </div>
        </div>

        <div className="flex min-h-[240px] items-center justify-center rounded-lg bg-[var(--muted)] p-4">
          {n === 0 ? (
            <p className="text-sm text-[var(--muted-foreground)]">Empty chessboard.</p>
          ) : (
            <div
              role="grid"
              aria-label={`${n} by ${n} N-Queens board`}
              className="grid gap-1 rounded-md border-2 border-[var(--border)] bg-[var(--border)] p-1"
              style={{ gridTemplateColumns: `repeat(${n}, minmax(0, 1fr))` }}
            >
              {board.map((rowArr, r) =>
                rowArr.map((cellVal, c) => {
                  const hasQueen = cellVal === 1;
                  const isActive = r === activeRow && c === activeCol;
                  const isConflict = conflictSet.has(`${r},${c}`);
                  const isDarkSquare = (r + c) % 2 === 1;

                  let squareClass = isDarkSquare
                    ? 'bg-[var(--muted-foreground)]/20'
                    : 'bg-[var(--card)]';
                  if (isConflict) {
                    squareClass =
                      'bg-[var(--viz-swap)]/30 ring-2 ring-inset ring-[var(--viz-swap)]';
                  } else if (isActive) {
                    squareClass =
                      'bg-[var(--viz-compare)]/25 ring-2 ring-inset ring-[var(--viz-compare)]';
                  }

                  return (
                    <div
                      key={`${r}-${c}`}
                      role="gridcell"
                      data-testid={`queen-cell-${r}-${c}`}
                      aria-label={`Row ${r} Column ${c}${hasQueen ? ', Queen' : ''}${isConflict ? ', Conflict' : ''}`}
                      className={`flex h-11 w-11 items-center justify-center rounded-xs text-xl transition-colors duration-150 motion-reduce:transition-none sm:h-12 sm:w-12 ${squareClass}`}
                    >
                      {hasQueen ? (
                        <span role="img" aria-label="Queen" className="select-none">
                          ♛
                        </span>
                      ) : isActive && conflictSet.size > 0 ? (
                        <span
                          className="font-mono text-xs font-bold text-[var(--viz-swap)]"
                          aria-hidden="true"
                        >
                          ×
                        </span>
                      ) : null}
                    </div>
                  );
                }),
              )}
            </div>
          )}
        </div>
      </div>
    );
  }

  const candidates = parseNumberArray(snapshot.candidates);
  const path = parseNumberArray(snapshot.path);
  const used = parseBooleanArray(snapshot.used);
  const currentIndex = typeof snapshot.index === 'number' ? snapshot.index : -1;
  const solutions = parseSolutionsList(snapshot.solutions);
  const action =
    typeof snapshot.action === 'string' && snapshot.action
      ? snapshot.action
      : (operationType ?? 'STEP');

  return (
    <div data-testid="backtracking-renderer" className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5 text-xs">
          <Badge variant={actionVariant(action)}>Action: {action}</Badge>
          {slug ? <Badge variant="outline">{slug}</Badge> : null}
          <Badge variant="success">Solutions: {solutions.length}</Badge>
        </div>
      </div>

      <div className="space-y-3 rounded-lg bg-[var(--muted)] p-4">
        <div>
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">Candidates</p>
          <div className="flex flex-wrap gap-2">
            {candidates.map((val, idx) => {
              const isUsed = used !== null ? Boolean(used[idx]) : false;
              const isCurrent = used === null && idx === currentIndex;
              const isDecided = used === null && currentIndex >= 0 && idx < currentIndex;

              let chipClass = 'border-[var(--border)] bg-[var(--card)] text-[var(--foreground)]';
              if (isCurrent) {
                chipClass =
                  'border-2 border-[var(--viz-compare)] bg-[var(--viz-compare)]/20 font-bold text-[var(--foreground)]';
              } else if (isUsed) {
                chipClass =
                  'border-[var(--viz-visited)] bg-[var(--viz-visited)]/15 text-[var(--muted-foreground)] opacity-75';
              } else if (isDecided) {
                chipClass = 'border-[var(--border)] bg-[var(--card)]/70 opacity-75';
              }

              return (
                <div
                  key={`${val}-${idx}`}
                  data-testid={`candidate-${idx}`}
                  className={`flex min-w-[44px] flex-col items-center rounded-md border px-2.5 py-1.5 font-mono text-sm tabular-nums ${chipClass}`}
                >
                  <span>{val}</span>
                  <span className="text-[10px] text-[var(--muted-foreground)]">
                    {isUsed ? 'used' : isCurrent ? 'active' : `[${idx}]`}
                  </span>
                </div>
              );
            })}
          </div>
        </div>

        <div>
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">
            Current Recursion Path
          </p>
          <div className="flex min-h-[40px] flex-wrap items-center gap-1.5 rounded-md border border-[var(--border)] bg-[var(--card)] px-3 py-2 font-mono text-sm tabular-nums">
            {path.length === 0 ? (
              <span className="text-xs text-[var(--muted-foreground)]">[] (empty)</span>
            ) : (
              path.map((val, idx) => (
                <Badge key={`${val}-${idx}`} variant="primary" className="font-mono">
                  {val}
                </Badge>
              ))
            )}
          </div>
        </div>

        <div>
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">
            Collected Solutions ({solutions.length})
          </p>
          <div className="flex max-h-40 flex-wrap gap-1.5 overflow-y-auto rounded-md border border-[var(--border)] bg-[var(--card)] p-2.5 font-mono text-xs tabular-nums">
            {solutions.length === 0 ? (
              <span className="text-[var(--muted-foreground)]">None recorded yet</span>
            ) : (
              solutions.map((sol, idx) => (
                <span
                  key={idx}
                  className="rounded border border-[var(--viz-sorted)]/50 bg-[var(--viz-sorted)]/15 px-2 py-0.5 text-[var(--foreground)]"
                >
                  [{sol.join(', ')}]
                </span>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
