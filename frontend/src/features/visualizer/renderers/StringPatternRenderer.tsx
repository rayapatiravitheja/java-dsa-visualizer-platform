import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

export interface StringPatternRendererProps {
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
  variables?: Record<string, unknown>;
}

function parseNumberArray(raw: unknown): number[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((v): v is number => typeof v === 'number');
}

export function StringPatternRenderer({
  snapshot,
  operationType,
  variables,
}: StringPatternRendererProps) {
  const text = typeof snapshot.text === 'string' ? snapshot.text : '';
  const pattern = typeof snapshot.pattern === 'string' ? snapshot.pattern : '';
  const textIndex = typeof snapshot.textIndex === 'number' ? snapshot.textIndex : -1;
  const patternIndex = typeof snapshot.patternIndex === 'number' ? snapshot.patternIndex : -1;
  const patternOffset =
    typeof snapshot.patternOffset === 'number' && snapshot.patternOffset >= 0
      ? snapshot.patternOffset
      : 0;
  const matchedIndices = parseNumberArray(snapshot.matchedIndices);
  const auxArray = Array.isArray(snapshot.auxArray) ? parseNumberArray(snapshot.auxArray) : null;
  const auxLabel =
    typeof snapshot.auxLabel === 'string' && snapshot.auxLabel.trim().length > 0
      ? snapshot.auxLabel
      : 'Auxiliary Array';

  const totalCols = Math.max(text.length, patternOffset + pattern.length);
  const alignedCharMatch =
    textIndex >= 0 &&
    textIndex < text.length &&
    patternIndex >= 0 &&
    patternIndex < pattern.length &&
    textIndex === patternOffset + patternIndex
      ? text[textIndex] === pattern[patternIndex]
      : null;

  const isInMatchedSpan = (idx: number) =>
    pattern.length > 0 &&
    matchedIndices.some((start) => idx >= start && idx < start + pattern.length);

  const hashPattern = variables?.hashPattern;
  const hashWindow = variables?.hashWindow;
  const zLeft = variables?.L;
  const zRight = variables?.R;

  return (
    <div data-testid="string-pattern-renderer" className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5 text-xs">
          {operationType === 'FOUND' ? (
            <Badge variant="success">Match Found</Badge>
          ) : operationType === 'NOT_FOUND' ? (
            <Badge variant="warning">No Match</Badge>
          ) : null}
          <Badge variant="primary" className="font-mono">
            Offset: {patternOffset}
          </Badge>
          {typeof hashPattern === 'number' || typeof hashPattern === 'string' ? (
            <Badge variant="outline" className="font-mono">
              patHash={String(hashPattern)}
            </Badge>
          ) : null}
          {typeof hashWindow === 'number' || typeof hashWindow === 'string' ? (
            <Badge variant="outline" className="font-mono">
              winHash={String(hashWindow)}
            </Badge>
          ) : null}
          {typeof zLeft === 'number' && typeof zRight === 'number' ? (
            <Badge variant="accent" className="font-mono">
              Z-Box: [{zLeft}, {zRight}]
            </Badge>
          ) : null}
        </div>

        <div className="flex flex-wrap items-center gap-3 text-[11px] text-[var(--muted-foreground)]">
          <span className="inline-flex items-center gap-1">
            <span
              className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-compare)] bg-[var(--viz-compare)]/30"
              aria-hidden="true"
            />
            Cursor
          </span>
          <span className="inline-flex items-center gap-1">
            <span
              className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-sorted)] bg-[var(--viz-sorted)]/30"
              aria-hidden="true"
            />
            Match
          </span>
          <span className="inline-flex items-center gap-1">
            <span
              className="h-2.5 w-2.5 rounded-xs border border-[var(--viz-swap)] bg-[var(--viz-swap)]/30"
              aria-hidden="true"
            />
            Mismatch
          </span>
        </div>
      </div>

      <div className="overflow-x-auto rounded-lg bg-[var(--muted)] p-4">
        {totalCols === 0 ? (
          <div className="flex min-h-[160px] items-center justify-center text-sm text-[var(--muted-foreground)]">
            No string data in trace state.
          </div>
        ) : (
          <div className="inline-flex min-w-full flex-col gap-2">
            {/* Index header row */}
            <div className="flex items-center gap-1">
              <span className="w-16 shrink-0 text-right font-mono text-[11px] font-medium text-[var(--muted-foreground)]">
                Index
              </span>
              {Array.from({ length: totalCols }, (_, col) => (
                <span
                  key={col}
                  className="w-8 shrink-0 text-center font-mono text-[10px] text-[var(--muted-foreground)] tabular-nums"
                >
                  {col}
                </span>
              ))}
            </div>

            {/* Text row */}
            <div className="flex items-center gap-1" aria-label="Text characters">
              <span className="w-16 shrink-0 text-right font-mono text-xs font-semibold text-[var(--foreground)]">
                Text
              </span>
              {Array.from({ length: totalCols }, (_, col) => {
                if (col >= text.length) {
                  return <div key={col} className="h-9 w-8 shrink-0" aria-hidden="true" />;
                }
                const ch = text[col];
                const isCursor = col === textIndex;
                const isMatched = isInMatchedSpan(col);

                let boxClass = 'border-[var(--border)] bg-[var(--card)] text-[var(--foreground)]';
                if (isCursor && alignedCharMatch === false) {
                  boxClass =
                    'border-2 border-[var(--viz-swap)] bg-[var(--viz-swap)]/20 font-bold text-[var(--foreground)]';
                } else if (isCursor && alignedCharMatch === true) {
                  boxClass =
                    'border-2 border-[var(--viz-sorted)] bg-[var(--viz-sorted)]/20 font-bold text-[var(--foreground)]';
                } else if (isCursor) {
                  boxClass =
                    'border-2 border-[var(--viz-compare)] bg-[var(--viz-compare)]/20 font-bold text-[var(--foreground)]';
                } else if (isMatched) {
                  boxClass =
                    'border-[var(--viz-sorted)] bg-[var(--viz-sorted)]/15 font-semibold text-[var(--foreground)]';
                }

                return (
                  <div key={col} className="flex w-8 shrink-0 flex-col items-center gap-0.5">
                    <div
                      data-testid={`text-char-${col}`}
                      aria-label={`text[${col}] = ${ch}`}
                      className={`flex h-9 w-8 items-center justify-center rounded border font-mono text-sm transition-colors duration-150 motion-reduce:transition-none ${boxClass}`}
                    >
                      {ch}
                    </div>
                    <span className="min-h-[14px] font-mono text-[10px] font-semibold text-[var(--viz-compare)] tabular-nums">
                      {isCursor ? `i=${textIndex}` : ''}
                    </span>
                  </div>
                );
              })}
            </div>

            {/* Pattern row shifted by patternOffset */}
            <div className="flex items-center gap-1" aria-label="Pattern characters">
              <span className="w-16 shrink-0 text-right font-mono text-xs font-semibold text-[var(--primary)]">
                Pattern
              </span>
              {Array.from({ length: patternOffset }, (_, spacer) => (
                <div key={`sp-${spacer}`} className="h-9 w-8 shrink-0" aria-hidden="true" />
              ))}
              {Array.from(pattern).map((ch, pIdx) => {
                const isCursor = pIdx === patternIndex;
                let boxClass = 'border-[var(--primary)]/50 bg-[var(--card)] text-[var(--primary)]';
                if (isCursor && alignedCharMatch === false) {
                  boxClass =
                    'border-2 border-[var(--viz-swap)] bg-[var(--viz-swap)]/20 font-bold text-[var(--foreground)]';
                } else if (isCursor && alignedCharMatch === true) {
                  boxClass =
                    'border-2 border-[var(--viz-sorted)] bg-[var(--viz-sorted)]/20 font-bold text-[var(--foreground)]';
                } else if (isCursor) {
                  boxClass =
                    'border-2 border-[var(--viz-compare)] bg-[var(--viz-compare)]/20 font-bold text-[var(--foreground)]';
                }

                return (
                  <div key={pIdx} className="flex w-8 shrink-0 flex-col items-center gap-0.5">
                    <div
                      data-testid={`pattern-char-${pIdx}`}
                      aria-label={`pattern[${pIdx}] = ${ch}`}
                      className={`flex h-9 w-8 items-center justify-center rounded border font-mono text-sm transition-colors duration-150 motion-reduce:transition-none ${boxClass}`}
                    >
                      {ch}
                    </div>
                    <span className="min-h-[14px] font-mono text-[10px] font-semibold text-[var(--primary)] tabular-nums">
                      {isCursor ? `j=${patternIndex}` : ''}
                    </span>
                  </div>
                );
              })}
            </div>
          </div>
        )}
      </div>

      <div className="grid gap-2 sm:grid-cols-2">
        <div className="rounded-lg border border-[var(--border)] bg-[var(--card)] p-2.5">
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">
            Matched Start Indices
          </p>
          <div className="flex flex-wrap gap-1.5">
            {matchedIndices.length === 0 ? (
              <span className="text-xs text-[var(--muted-foreground)]">None yet</span>
            ) : (
              matchedIndices.map((idx, i) => (
                <Badge key={`${idx}-${i}`} variant="success" className="font-mono">
                  @{idx}
                </Badge>
              ))
            )}
          </div>
        </div>

        {auxArray !== null && auxArray.length > 0 ? (
          <div className="rounded-lg border border-[var(--border)] bg-[var(--card)] p-2.5">
            <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">{auxLabel}</p>
            <div className="flex flex-wrap gap-1 font-mono text-xs tabular-nums">
              {auxArray.map((val, idx) => {
                const isAuxActive =
                  (auxLabel === 'LPS' && textIndex < 0 && idx === patternIndex) ||
                  (typeof variables?.i === 'number' && auxLabel !== 'LPS' && idx === variables.i);
                return (
                  <div
                    key={idx}
                    className={`flex min-w-[28px] flex-col items-center rounded border px-1.5 py-0.5 ${
                      isAuxActive
                        ? 'border-[var(--viz-compare)] bg-[var(--viz-compare)]/20 font-bold'
                        : 'border-[var(--border)] bg-[var(--muted)]/50'
                    }`}
                  >
                    <span className="text-[10px] text-[var(--muted-foreground)]">[{idx}]</span>
                    <span>{val}</span>
                  </div>
                );
              })}
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}
