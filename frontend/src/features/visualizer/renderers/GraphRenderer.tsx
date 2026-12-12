import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

interface GraphEdgeRaw {
  from: number;
  to: number;
  weight?: number;
}

export interface GraphRendererProps {
  slug: string;
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
}

function parseNumberArray(raw: unknown): number[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((v): v is number => typeof v === 'number');
}

function parseEdges(raw: unknown): GraphEdgeRaw[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((item): item is GraphEdgeRaw => {
    if (typeof item !== 'object' || item === null) {
      return false;
    }
    const edge = item as GraphEdgeRaw;
    return typeof edge.from === 'number' && typeof edge.to === 'number';
  });
}

function parseDistances(raw: unknown): Map<number, number> | null {
  if (typeof raw !== 'object' || raw === null || Array.isArray(raw)) {
    return null;
  }
  const map = new Map<number, number>();
  for (const [k, v] of Object.entries(raw)) {
    const id = Number(k);
    if (!Number.isNaN(id) && typeof v === 'number') {
      map.set(id, v);
    }
  }
  return map;
}

export function GraphRenderer({ slug, snapshot, operationType }: GraphRendererProps) {
  const nodes = parseNumberArray(snapshot.nodes);
  const edges = parseEdges(snapshot.edges);
  const visited = parseNumberArray(snapshot.visited);
  const frontier = parseNumberArray(snapshot.frontier);
  const activeNode = typeof snapshot.activeNode === 'number' ? snapshot.activeNode : null;
  const activeEdgeRaw = Array.isArray(snapshot.activeEdge) ? snapshot.activeEdge : null;
  const activeEdge: [number, number] | null =
    activeEdgeRaw &&
    activeEdgeRaw.length === 2 &&
    typeof activeEdgeRaw[0] === 'number' &&
    typeof activeEdgeRaw[1] === 'number'
      ? [activeEdgeRaw[0], activeEdgeRaw[1]]
      : null;
  const distances = parseDistances(snapshot.distances);

  const visitedSet = new Set(visited);
  const frontierSet = new Set(frontier);
  const width = 640;
  const height = 280;
  const cx = width / 2;
  const cy = height / 2;
  const radius = nodes.length <= 2 ? 75 : Math.min(105, 65 + nodes.length * 6);

  const positions = new Map<number, { x: number; y: number }>();
  nodes.forEach((nodeId, idx) => {
    const angle = -Math.PI / 2 + (2 * Math.PI * idx) / Math.max(1, nodes.length);
    positions.set(nodeId, {
      x: Math.round(cx + radius * Math.cos(angle)),
      y: Math.round(cy + radius * Math.sin(angle)),
    });
  });

  return (
    <div className="space-y-3">
      <div className="overflow-x-auto rounded-lg bg-[var(--muted)] p-3">
        {nodes.length === 0 ? (
          <div className="flex min-h-[200px] items-center justify-center text-sm text-[var(--muted-foreground)]">
            No vertices in graph state.
          </div>
        ) : (
          <svg
            data-testid="graph-svg"
            viewBox={`0 0 ${width} ${height}`}
            className="mx-auto h-auto w-full max-w-[640px]"
            role="img"
            aria-label={`${slug} graph visualization`}
          >
            {edges.map((edge, idx) => {
              const p1 = positions.get(edge.from);
              const p2 = positions.get(edge.to);
              if (!p1 || !p2) {
                return null;
              }
              const isEdgeActive =
                activeEdge !== null &&
                ((activeEdge[0] === edge.from && activeEdge[1] === edge.to) ||
                  (activeEdge[1] === edge.from && activeEdge[0] === edge.to));
              const mx = Math.round((p1.x + p2.x) / 2);
              const my = Math.round((p1.y + p2.y) / 2);

              return (
                <g key={`${edge.from}-${edge.to}-${idx}`}>
                  <line
                    x1={p1.x}
                    y1={p1.y}
                    x2={p2.x}
                    y2={p2.y}
                    stroke={isEdgeActive ? 'var(--viz-swap)' : 'var(--border)'}
                    strokeWidth={isEdgeActive ? 3 : 2}
                  />
                  {typeof edge.weight === 'number' ? (
                    <g>
                      <rect
                        x={mx - 10}
                        y={my - 9}
                        width={20}
                        height={18}
                        rx={4}
                        fill="var(--card)"
                        stroke={isEdgeActive ? 'var(--viz-swap)' : 'var(--border)'}
                      />
                      <text
                        x={mx}
                        y={my + 4}
                        textAnchor="middle"
                        fontSize="10"
                        fontWeight="600"
                        fill="var(--foreground)"
                      >
                        {edge.weight}
                      </text>
                    </g>
                  ) : null}
                </g>
              );
            })}

            {nodes.map((nodeId) => {
              const pos = positions.get(nodeId);
              if (!pos) {
                return null;
              }
              const isActive = nodeId === activeNode;
              const isVisited = visitedSet.has(nodeId);
              const isFrontier = frontierSet.has(nodeId);

              const fill = isActive
                ? 'var(--viz-compare)'
                : isVisited
                  ? operationType === 'DONE'
                    ? 'var(--viz-sorted)'
                    : 'var(--viz-visited)'
                  : 'var(--card)';

              const stroke = isActive
                ? 'var(--viz-compare)'
                : isFrontier
                  ? 'var(--viz-pivot)'
                  : isVisited
                    ? 'var(--viz-visited)'
                    : 'var(--border)';

              const textFill = isActive || isVisited ? '#ffffff' : 'var(--foreground)';
              const distVal = distances?.get(nodeId);

              return (
                <g key={nodeId}>
                  {isActive ? (
                    <circle
                      cx={pos.x}
                      cy={pos.y}
                      r={24}
                      fill="none"
                      stroke="var(--viz-compare)"
                      strokeWidth={2}
                      strokeDasharray="4 3"
                    />
                  ) : null}
                  <circle
                    cx={pos.x}
                    cy={pos.y}
                    r={19}
                    fill={fill}
                    stroke={stroke}
                    strokeWidth={2.5}
                  />
                  <text
                    x={pos.x}
                    y={pos.y + 4}
                    textAnchor="middle"
                    fontSize="12"
                    fontWeight="700"
                    fill={textFill}
                  >
                    {nodeId}
                  </text>
                  {distances ? (
                    <text
                      x={pos.x}
                      y={pos.y + 33}
                      textAnchor="middle"
                      fontSize="10"
                      fill="var(--muted-foreground)"
                    >
                      d={distVal !== undefined ? distVal : 'INF'}
                    </text>
                  ) : null}
                </g>
              );
            })}
          </svg>
        )}
      </div>

      <div className="grid gap-2 sm:grid-cols-2">
        <div className="rounded-lg border border-[var(--border)] bg-[var(--card)] p-2.5">
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">Visited Order</p>
          <div className="flex flex-wrap gap-1">
            {visited.length === 0 ? (
              <span className="text-xs text-[var(--muted-foreground)]">None yet</span>
            ) : (
              visited.map((n, i) => (
                <Badge key={`${n}-${i}`} variant="accent">
                  {n}
                </Badge>
              ))
            )}
          </div>
        </div>

        <div className="rounded-lg border border-[var(--border)] bg-[var(--card)] p-2.5">
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">
            {slug === 'dijkstra'
              ? 'Frontier Priority Queue'
              : slug === 'dfs'
                ? 'Active Frontier'
                : 'Frontier Queue'}
          </p>
          <div className="flex flex-wrap gap-1">
            {frontier.length === 0 ? (
              <span className="text-xs text-[var(--muted-foreground)]">Empty</span>
            ) : (
              frontier.map((n, i) => (
                <Badge key={`${n}-${i}`} variant="outline">
                  {n}
                </Badge>
              ))
            )}
          </div>
        </div>
      </div>

      {distances ? (
        <div className="rounded-lg border border-[var(--border)] bg-[var(--card)] p-2.5">
          <p className="mb-1.5 text-xs font-medium text-[var(--muted-foreground)]">
            Shortest Distances
          </p>
          <div className="flex flex-wrap gap-2 font-mono text-xs tabular-nums">
            {nodes.map((nodeId) => {
              const d = distances.get(nodeId);
              return (
                <span
                  key={nodeId}
                  className="rounded border border-[var(--border)] bg-[var(--muted)]/50 px-2 py-0.5"
                >
                  dist[{nodeId}] = {d !== undefined ? d : 'INF'}
                </span>
              );
            })}
          </div>
        </div>
      ) : null}
    </div>
  );
}
