import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ArrayBarRenderer } from '@/features/visualizer/renderers/ArrayBarRenderer';
import { BacktrackingBoardRenderer } from '@/features/visualizer/renderers/BacktrackingBoardRenderer';
import { DpGridRenderer } from '@/features/visualizer/renderers/DpGridRenderer';
import { GraphRenderer } from '@/features/visualizer/renderers/GraphRenderer';
import { LinearStructureRenderer } from '@/features/visualizer/renderers/LinearStructureRenderer';
import { StringPatternRenderer } from '@/features/visualizer/renderers/StringPatternRenderer';
import { TreeRenderer } from '@/features/visualizer/renderers/TreeRenderer';

describe('Visualization Renderers', () => {
  it('renders ArrayBarRenderer with values, indices, pointer cues, and FOUND badge', () => {
    render(
      <ArrayBarRenderer
        snapshot={{ array: [5, 1, 4], activeIndices: [0, 1], sortedIndices: [2], pivotIndex: 1 }}
        operationType="COMPARE"
        variables={{ i: 0, j: 1 }}
      />,
    );

    expect(screen.getByTestId('array-bar-renderer')).toBeInTheDocument();
    expect(screen.getByText('5')).toBeInTheDocument();
    expect(screen.getByText('[0]')).toBeInTheDocument();
    expect(screen.getByText(/i=0/i)).toBeInTheDocument();
    expect(screen.getAllByText(/pivot/i).length).toBeGreaterThanOrEqual(2);

    render(
      <ArrayBarRenderer
        snapshot={{ array: [2, 7, 9], activeIndices: [1], sortedIndices: [1], pivotIndex: 1 }}
        operationType="FOUND"
        variables={{ foundIndex: 1, target: 7 }}
      />,
    );
    expect(screen.getByText(/Target Found/i)).toBeInTheDocument();
  });

  it('renders LinearStructureRenderer for Stack, Queue, and Linked List', () => {
    const { rerender } = render(
      <LinearStructureRenderer
        slug="stack"
        snapshot={{ items: [10, 20, 30], top: 2 }}
        operationType="ENQUEUE"
      />,
    );
    expect(screen.getByText('TOP')).toBeInTheDocument();
    expect(screen.getByText('30')).toBeInTheDocument();

    rerender(
      <LinearStructureRenderer
        slug="queue"
        snapshot={{ items: [11, 22], front: 0, rear: 1 }}
        operationType="ENQUEUE"
      />,
    );
    expect(screen.getByText('FRONT')).toBeInTheDocument();
    expect(screen.getByText('REAR')).toBeInTheDocument();

    rerender(
      <LinearStructureRenderer
        slug="linked-list"
        snapshot={{ items: [4, 8], head: 0, tail: 1, activeIndex: 1 }}
        operationType="ASSIGN"
      />,
    );
    expect(screen.getByText('HEAD')).toBeInTheDocument();
    expect(screen.getByText('TAIL')).toBeInTheDocument();
    expect(screen.getByText('null')).toBeInTheDocument();
  });

  it('renders TreeRenderer for AVL rotations and Binary Heap dual view', () => {
    const { rerender } = render(
      <TreeRenderer
        slug="avl"
        snapshot={{
          nodes: [
            { id: 20, left: 10, right: 30, height: 2, balance: 0 },
            { id: 10, left: null, right: null, height: 1, balance: 0 },
            { id: 30, left: null, right: null, height: 1, balance: 0 },
          ],
          edges: [
            { from: 20, to: 10, side: 'L' },
            { from: 20, to: 30, side: 'R' },
          ],
          activeNode: 20,
          rotation: 'RR',
        }}
        operationType="ROTATE"
      />,
    );
    expect(screen.getByTestId('tree-svg')).toBeInTheDocument();
    expect(screen.getByText(/Rotation: RR/i)).toBeInTheDocument();
    expect(screen.getByText('20')).toBeInTheDocument();

    rerender(
      <TreeRenderer
        slug="binary-heap"
        snapshot={{
          array: [5, 15, 30],
          activeIndices: [0],
          nodes: [
            { id: 0, val: 5, left: 1, right: 2 },
            { id: 1, val: 15, left: null, right: null },
            { id: 2, val: 30, left: null, right: null },
          ],
          edges: [
            { from: 0, to: 1, side: 'L' },
            { from: 0, to: 2, side: 'R' },
          ],
        }}
        operationType="SWAP"
      />,
    );
    expect(screen.getByText(/Heap Array Representation/i)).toBeInTheDocument();
    expect(screen.getAllByText('5')).toHaveLength(2);
  });

  it('renders GraphRenderer with BFS traversal strips and Dijkstra distances', () => {
    const { rerender } = render(
      <GraphRenderer
        slug="bfs"
        snapshot={{
          nodes: [0, 1, 2],
          edges: [
            { from: 0, to: 1 },
            { from: 0, to: 2 },
          ],
          visited: [0, 1],
          frontier: [2],
          activeNode: 1,
        }}
        operationType="VISIT"
      />,
    );
    expect(screen.getByTestId('graph-svg')).toBeInTheDocument();
    expect(screen.getByText(/Visited/i)).toBeInTheDocument();
    expect(screen.getByText(/Frontier Queue/i)).toBeInTheDocument();

    rerender(
      <GraphRenderer
        slug="dijkstra"
        snapshot={{
          nodes: [0, 1, 2],
          edges: [
            { from: 0, to: 1, weight: 4 },
            { from: 0, to: 2, weight: 1 },
          ],
          visited: [0],
          frontier: [2, 1],
          activeNode: 2,
          activeEdge: [0, 2],
          distances: { '0': 0, '2': 1 },
        }}
        operationType="ASSIGN"
      />,
    );
    expect(screen.getByText(/Shortest Distances/i)).toBeInTheDocument();
    expect(screen.getByText(/dist\[1\] = INF/i)).toBeInTheDocument();
    expect(screen.getByText(/dist\[2\] = 1/i)).toBeInTheDocument();
  });

  it('renders DpGridRenderer with row/col labels, active cell, dependencies, and reconstruction mode', () => {
    render(
      <DpGridRenderer
        snapshot={{
          grid: [
            [0, 0, 0],
            [0, 1, 1],
          ],
          rowLabels: ['0 (empty)', 'I1 (w=1,v=1)'],
          colLabels: ['0', '1', '2'],
          activeCell: [1, 2],
          dependencyCells: [
            [0, 2],
            [0, 1],
          ],
          highlightedCells: [[1, 2]],
          mode: 'RECONSTRUCT',
        }}
        operationType="HIGHLIGHT"
      />,
    );

    expect(screen.getByTestId('dp-grid-renderer')).toBeInTheDocument();
    expect(screen.getByRole('table', { name: /Dynamic Programming table/i })).toBeInTheDocument();
    expect(screen.getByText('Mode: RECONSTRUCT')).toBeInTheDocument();
    expect(screen.getByText('I1 (w=1,v=1)')).toBeInTheDocument();
    expect(screen.getByText('dp[1][2]')).toBeInTheDocument();
  });

  it('renders StringPatternRenderer with aligned pattern offset, cursors, matches, and LPS array', () => {
    render(
      <StringPatternRenderer
        snapshot={{
          text: 'ababcababd',
          pattern: 'ababd',
          textIndex: 9,
          patternIndex: 4,
          patternOffset: 5,
          matchedIndices: [5],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        }}
        operationType="FOUND"
      />,
    );

    expect(screen.getByTestId('string-pattern-renderer')).toBeInTheDocument();
    expect(screen.getByText('Match Found')).toBeInTheDocument();
    expect(screen.getByText('Offset: 5')).toBeInTheDocument();
    expect(screen.getByText('i=9')).toBeInTheDocument();
    expect(screen.getByText('j=4')).toBeInTheDocument();
    expect(screen.getByText('@5')).toBeInTheDocument();
    expect(screen.getByText('LPS')).toBeInTheDocument();
  });

  it('renders BacktrackingBoardRenderer for N-Queens board and Subsets/Permutations decision paths', () => {
    const { rerender } = render(
      <BacktrackingBoardRenderer
        slug="n-queens"
        snapshot={{
          board: [
            [0, 1, 0, 0],
            [0, 0, 0, 1],
            [1, 0, 0, 0],
            [0, 0, 0, 0],
          ],
          row: 3,
          col: 2,
          conflicts: [[1, 3]],
          solutionsCount: 1,
        }}
        operationType="COMPARE"
      />,
    );

    expect(screen.getByTestId('backtracking-renderer')).toBeInTheDocument();
    expect(screen.getByRole('grid', { name: /4 by 4 N-Queens board/i })).toBeInTheDocument();
    expect(screen.getAllByLabelText('Queen')).toHaveLength(3);
    expect(screen.getByText('Solutions: 1')).toBeInTheDocument();
    expect(screen.getByText('Conflicts: 1')).toBeInTheDocument();

    rerender(
      <BacktrackingBoardRenderer
        slug="permutations"
        snapshot={{
          candidates: [1, 2, 3],
          path: [1, 3],
          used: [true, false, true],
          solutions: [[1, 2, 3]],
          action: 'CHOOSE',
        }}
        operationType="ASSIGN"
      />,
    );

    expect(screen.getByText('Action: CHOOSE')).toBeInTheDocument();
    expect(screen.getByText('Collected Solutions (1)')).toBeInTheDocument();
    expect(screen.getByText('[1, 2, 3]')).toBeInTheDocument();
    expect(screen.getAllByText('used')).toHaveLength(2);
  });

  it('renders StringPatternRenderer for Rabin-Karp hashes and Z-Algorithm Z-Box, Z-Array, and mismatches', () => {
    const { rerender } = render(
      <StringPatternRenderer
        snapshot={{
          text: 'abracadabra',
          pattern: 'abra',
          textIndex: 0,
          patternIndex: 0,
          patternOffset: 0,
          matchedIndices: [0],
        }}
        variables={{ hashPattern: 24, hashWindow: 19 }}
        operationType="COMPARE"
      />,
    );

    expect(screen.getByText('patHash=24')).toBeInTheDocument();
    expect(screen.getByText('winHash=19')).toBeInTheDocument();

    rerender(
      <StringPatternRenderer
        snapshot={{
          text: 'aabxacb',
          pattern: 'aab',
          textIndex: 5,
          patternIndex: 2,
          patternOffset: 3,
          matchedIndices: [0],
          auxArray: [0, 1, 0, 0, 2, 0, 0],
          auxLabel: 'Z-Array',
        }}
        variables={{ L: 3, R: 5, i: 5 }}
        operationType="COMPARE"
      />,
    );

    expect(screen.getByText('Z-Box: [3, 5]')).toBeInTheDocument();
    expect(screen.getByText('Z-Array')).toBeInTheDocument();
    expect(screen.getByText('[5]').closest('div')).toHaveClass('font-bold');
    expect(screen.getByTestId('text-char-5')).toHaveClass('border-[var(--viz-swap)]');
    expect(screen.getByTestId('pattern-char-2')).toHaveClass('border-[var(--viz-swap)]');
  });

  it('renders BacktrackingBoardRenderer for subsets-power-set with index cursor and INCLUDE/RECORD actions', () => {
    const { rerender } = render(
      <BacktrackingBoardRenderer
        slug="subsets-power-set"
        snapshot={{
          candidates: [1, 2, 3],
          path: [1, 3],
          index: 2,
          solutions: [[], [1]],
          action: 'INCLUDE',
        }}
        operationType="ASSIGN"
      />,
    );

    expect(screen.getByText('Action: INCLUDE')).toBeInTheDocument();
    expect(screen.getByText('subsets-power-set')).toBeInTheDocument();
    expect(screen.getByTestId('candidate-2')).toHaveTextContent('active');
    expect(screen.queryByText('used')).not.toBeInTheDocument();

    rerender(
      <BacktrackingBoardRenderer
        slug="subsets-power-set"
        snapshot={{
          candidates: [1, 2, 3],
          path: [1, 3],
          index: 3,
          solutions: [[], [1], [1, 3]],
          action: 'RECORD',
        }}
        operationType="FOUND"
      />,
    );

    expect(screen.getByText('Action: RECORD')).toBeInTheDocument();
    expect(screen.getByText('Solutions: 3')).toBeInTheDocument();
    expect(screen.getByText('[1, 3]')).toBeInTheDocument();
  });
});
