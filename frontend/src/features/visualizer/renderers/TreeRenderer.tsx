import { Badge } from '@/shared/ui/Badge';
import type { TraceOperationType } from '@/types/api';

interface TreeNodeRaw {
  id: number;
  val?: number;
  left?: number | null;
  right?: number | null;
  height?: number;
  balance?: number;
}

interface TreeEdgeRaw {
  from: number;
  to: number;
  side?: string;
}

interface PositionedNode {
  raw: TreeNodeRaw;
  x: number;
  y: number;
  displayValue: number;
}

export interface TreeRendererProps {
  slug: string;
  snapshot: Record<string, unknown>;
  operationType?: TraceOperationType;
}

function parseTreeNodes(raw: unknown): TreeNodeRaw[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((item): item is TreeNodeRaw => {
    return (
      typeof item === 'object' && item !== null && typeof (item as TreeNodeRaw).id === 'number'
    );
  });
}

function parseTreeEdges(raw: unknown): TreeEdgeRaw[] {
  if (!Array.isArray(raw)) {
    return [];
  }
  return raw.filter((item): item is TreeEdgeRaw => {
    if (typeof item !== 'object' || item === null) {
      return false;
    }
    const edge = item as TreeEdgeRaw;
    return typeof edge.from === 'number' && typeof edge.to === 'number';
  });
}

function computeInorderLayout(
  nodes: TreeNodeRaw[],
  width: number,
): { positions: Map<number, PositionedNode>; svgHeight: number } {
  const byId = new Map<number, TreeNodeRaw>();
  for (const node of nodes) {
    byId.set(node.id, node);
  }
  const childIds = new Set<number>();
  for (const node of nodes) {
    if (typeof node.left === 'number') {
      childIds.add(node.left);
    }
    if (typeof node.right === 'number') {
      childIds.add(node.right);
    }
  }
  const root = nodes.find((n) => !childIds.has(n.id)) ?? nodes[0];
  const inorderList: Array<{ node: TreeNodeRaw; depth: number }> = [];
  const visited = new Set<number>();

  const walk = (id: number | null | undefined, depth: number) => {
    if (typeof id !== 'number' || visited.has(id)) {
      return;
    }
    const current = byId.get(id);
    if (!current) {
      return;
    }
    visited.add(id);
    walk(current.left, depth + 1);
    inorderList.push({ node: current, depth });
    walk(current.right, depth + 1);
  };

  if (root) {
    walk(root.id, 0);
  }
  for (const node of nodes) {
    if (!visited.has(node.id)) {
      inorderList.push({ node, depth: 0 });
    }
  }

  const maxDepth = Math.max(0, ...inorderList.map((e) => e.depth));
  const svgHeight = Math.max(220, 76 + (maxDepth + 1) * 68);
  const padX = 56;
  const usableW = width - padX * 2;
  const positions = new Map<number, PositionedNode>();

  inorderList.forEach((entry, orderIdx) => {
    const ratio = inorderList.length <= 1 ? 0.5 : orderIdx / (inorderList.length - 1);
    positions.set(entry.node.id, {
      raw: entry.node,
      x: Math.round(padX + ratio * usableW),
      y: 44 + entry.depth * 66,
      displayValue: typeof entry.node.val === 'number' ? entry.node.val : entry.node.id,
    });
  });

  return { positions, svgHeight };
}

export function TreeRenderer({ slug, snapshot, operationType }: TreeRendererProps) {
  const nodes = parseTreeNodes(snapshot.nodes);
  const edges = parseTreeEdges(snapshot.edges);
  const activeNodeId = typeof snapshot.activeNode === 'number' ? snapshot.activeNode : null;
  const activeIndices = new Set(
    Array.isArray(snapshot.activeIndices)
      ? snapshot.activeIndices.filter((v): v is number => typeof v === 'number')
      : [],
  );
  const heapArray = Array.isArray(snapshot.array)
    ? snapshot.array.filter((v): v is number => typeof v === 'number')
    : [];
  const rotationLabel = typeof snapshot.rotation === 'string' ? snapshot.rotation : null;

  const width = 640;
  const { positions, svgHeight } = computeInorderLayout(nodes, width);
  const isHeap = slug === 'binary-heap' || slug === 'heap' || heapArray.length > 0;

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5">
          {rotationLabel ? <Badge variant="warning">Rotation: {rotationLabel}</Badge> : null}
          {operationType === 'FOUND' ? <Badge variant="success">Node Found</Badge> : null}
          {operationType === 'NOT_FOUND' ? <Badge variant="warning">Not Found</Badge> : null}
        </div>
        <span className="text-[11px] text-[var(--muted-foreground)] tabular-nums">
          {nodes.length} node{nodes.length === 1 ? '' : 's'}
        </span>
      </div>

      <div className="overflow-x-auto rounded-lg bg-[var(--muted)] p-3">
        {nodes.length === 0 ? (
          <div className="flex min-h-[200px] items-center justify-center text-sm text-[var(--muted-foreground)]">
            Empty tree state. Insert a value to build nodes.
          </div>
        ) : (
          <svg
            data-testid="tree-svg"
            viewBox={`0 0 ${width} ${svgHeight}`}
            className="mx-auto h-auto w-full max-w-[640px]"
            role="img"
            aria-label={`${slug} tree visualization`}
          >
            {edges.map((edge, idx) => {
              const fromPos = positions.get(edge.from);
              const toPos = positions.get(edge.to);
              if (!fromPos || !toPos) {
                return null;
              }
              const mx = Math.round((fromPos.x + toPos.x) / 2);
              const my = Math.round((fromPos.y + toPos.y) / 2);
              return (
                <g key={`${edge.from}-${edge.to}-${idx}`}>
                  <line
                    x1={fromPos.x}
                    y1={fromPos.y}
                    x2={toPos.x}
                    y2={toPos.y}
                    stroke="var(--border)"
                    strokeWidth={2}
                  />
                  {edge.side ? (
                    <text
                      x={mx}
                      y={my - 4}
                      textAnchor="middle"
                      fontSize="10"
                      fill="var(--muted-foreground)"
                    >
                      {edge.side}
                    </text>
                  ) : null}
                </g>
              );
            })}

            {Array.from(positions.values()).map((pos) => {
              const isHighlighted = pos.raw.id === activeNodeId || activeIndices.has(pos.raw.id);
              const stroke = isHighlighted
                ? operationType === 'ROTATE' || operationType === 'SWAP'
                  ? 'var(--viz-swap)'
                  : operationType === 'FOUND' || operationType === 'DONE'
                    ? 'var(--viz-sorted)'
                    : 'var(--viz-compare)'
                : 'var(--border)';

              const fill = isHighlighted
                ? operationType === 'FOUND'
                  ? 'var(--viz-sorted)'
                  : operationType === 'ROTATE' || operationType === 'SWAP'
                    ? 'var(--viz-swap)'
                    : 'var(--viz-compare)'
                : 'var(--card)';

              const textFill = isHighlighted ? '#ffffff' : 'var(--foreground)';
              const hasBalanceMeta =
                typeof pos.raw.height === 'number' && typeof pos.raw.balance === 'number';

              return (
                <g key={pos.raw.id}>
                  {isHighlighted ? (
                    <circle
                      cx={pos.x}
                      cy={pos.y}
                      r={24}
                      fill="none"
                      stroke={stroke}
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
                    strokeWidth={2}
                  />
                  <text
                    x={pos.x}
                    y={pos.y + 4}
                    textAnchor="middle"
                    fontSize="12"
                    fontWeight="700"
                    fill={textFill}
                  >
                    {pos.displayValue}
                  </text>
                  {hasBalanceMeta ? (
                    <text
                      x={pos.x}
                      y={pos.y + 34}
                      textAnchor="middle"
                      fontSize="10"
                      fill="var(--muted-foreground)"
                    >
                      h={pos.raw.height} bf={pos.raw.balance}
                    </text>
                  ) : null}
                </g>
              );
            })}
          </svg>
        )}
      </div>

      {isHeap && heapArray.length > 0 ? (
        <div className="space-y-1.5 rounded-lg border border-[var(--border)] bg-[var(--card)] p-3">
          <p className="text-xs font-medium text-[var(--muted-foreground)]">
            Heap Array Representation
          </p>
          <div className="flex flex-wrap gap-1.5">
            {heapArray.map((val, idx) => {
              const active = activeIndices.has(idx);
              return (
                <div
                  key={idx}
                  className={`flex min-w-[42px] flex-col items-center rounded border px-2 py-1 font-mono text-xs tabular-nums ${
                    active
                      ? 'border-[var(--viz-swap)] bg-[var(--viz-swap)]/15 font-bold'
                      : 'border-[var(--border)] bg-[var(--muted)]/50'
                  }`}
                >
                  <span>{val}</span>
                  <span className="text-[10px] text-[var(--muted-foreground)]">[{idx}]</span>
                </div>
              );
            })}
          </div>
        </div>
      ) : null}
    </div>
  );
}
