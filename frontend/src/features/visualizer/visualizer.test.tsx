import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { VisualizerPage } from '@/features/visualizer/VisualizerPage';

describe('VisualizerPage Step 13 Engine', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders ArrayBarRenderer, scrubber seek, 0.25x-4x speed, shortcuts toggle, and BR-002 validation', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'bubble-sort',
              name: 'Bubble Sort',
              category: 'SORTING',
              priorityTier: 'P0',
              timeComplexity: 'O(n^2)',
              spaceComplexity: 'O(1)',
              isDsLab: false,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/bubble-sort') {
        return new Response(
          JSON.stringify({
            slug: 'bubble-sort',
            name: 'Bubble Sort',
            category: 'SORTING',
            priorityTier: 'P0',
            description: 'Adjacent comparison sort',
            timeComplexity: 'O(n^2)',
            spaceComplexity: 'O(1)',
            referenceJavaCode: 'void sort(int[] a) {\n  int n = a.length;\n}',
            defaultInput: { arrayInput: [5, 1, 4] },
            maxInputSize: 30,
            isDsLab: false,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/bubble-sort/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'bubble-sort',
            referenceJavaCode: 'void sort(int[] a) {\n  int n = a.length;\n}',
            totalSteps: 2,
            steps: [
              {
                stepIndex: 0,
                operationType: 'COMPARE',
                activeLine: 1,
                stateSnapshot: { array: [5, 1, 4], activeIndices: [0, 1], sortedIndices: [] },
                variables: { i: 0, j: 0 },
                explanation: 'Compare 5 and 1',
                metrics: { comparisons: 1, swaps: 0, steps: 1 },
              },
              {
                stepIndex: 1,
                operationType: 'DONE',
                activeLine: 2,
                stateSnapshot: { array: [1, 4, 5], activeIndices: [], sortedIndices: [0, 1, 2] },
                variables: { n: 3 },
                explanation: 'Bubble Sort complete',
                metrics: { comparisons: 1, swaps: 1, steps: 2 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/bubble-sort']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByText('Compare 5 and 1')).toBeInTheDocument();
    expect(screen.getByTestId('array-bar-renderer')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Next step/i }));
    await waitFor(() => {
      expect(screen.getByText('Bubble Sort complete')).toBeInTheDocument();
    });

    const scrubber = screen.getByLabelText(/Seek trace step/i);
    fireEvent.change(scrubber, { target: { value: '0' } });
    expect(screen.getByText('Compare 5 and 1')).toBeInTheDocument();

    const speedSelect = screen.getByLabelText(/Playback speed/i);
    expect(screen.getByRole('option', { name: '0.25x' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: '4x' })).toBeInTheDocument();
    fireEvent.change(speedSelect, { target: { value: '4' } });

    fireEvent.click(screen.getByRole('button', { name: /Keyboard shortcuts/i }));
    expect(screen.getByText(/Play \/ Pause/i)).toBeInTheDocument();

    const input = screen.getByLabelText(/Custom Array Input/i);
    fireEvent.change(input, {
      target: {
        value: Array.from({ length: 31 }, (_, i) => i + 1).join(', '),
      },
    });
    fireEvent.click(screen.getByRole('button', { name: /Apply Input/i }));
    expect(await screen.findByText(/between 1 and 30 integers/i)).toBeInTheDocument();
  });

  it('renders TreeRenderer for binary-heap and calls /api/v1/ds-lab/heap/step with synced state', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'binary-heap',
              name: 'Min Binary Heap',
              category: 'TREE',
              priorityTier: 'P1',
              timeComplexity: 'O(log n)',
              spaceComplexity: 'O(n)',
              isDsLab: true,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/binary-heap') {
        return new Response(
          JSON.stringify({
            slug: 'binary-heap',
            name: 'Min Binary Heap',
            category: 'TREE',
            priorityTier: 'P1',
            description: 'Min binary heap',
            timeComplexity: 'O(log n)',
            spaceComplexity: 'O(n)',
            referenceJavaCode: 'void insertMinHeap() {}',
            defaultInput: { arrayInput: [20, 10] },
            maxInputSize: 30,
            isDsLab: true,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/binary-heap/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'binary-heap',
            referenceJavaCode: 'void insertMinHeap() {}',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: {
                  array: [10, 20],
                  items: [10, 20],
                  activeIndices: [],
                  nodes: [
                    { id: 0, val: 10, left: 1, right: null },
                    { id: 1, val: 20, left: null, right: null },
                  ],
                  edges: [{ from: 0, to: 1, side: 'L' }],
                },
                variables: { min: 10 },
                explanation: 'Min Binary Heap construction complete',
                metrics: { comparisons: 1, swaps: 1, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/ds-lab/heap/step' && init?.method === 'POST') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'binary-heap',
            referenceJavaCode: 'void insertMinHeap() {}',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: {
                  array: [3, 20, 10],
                  items: [3, 20, 10],
                  activeIndices: [0],
                  nodes: [
                    { id: 0, val: 3, left: 1, right: 2 },
                    { id: 1, val: 20, left: null, right: null },
                    { id: 2, val: 10, left: null, right: null },
                  ],
                  edges: [
                    { from: 0, to: 1, side: 'L' },
                    { from: 0, to: 2, side: 'R' },
                  ],
                },
                variables: { min: 3 },
                explanation: 'Heap insert(3) complete',
                metrics: { comparisons: 1, swaps: 1, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/binary-heap']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByTestId('tree-svg')).toBeInTheDocument();
    expect(screen.getByText(/Heap Array Representation/i)).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/^Value$/i), { target: { value: '3' } });
    fireEvent.click(screen.getByRole('button', { name: /Execute Op/i }));

    expect(await screen.findByText('Heap insert(3) complete')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/ds-lab/heap/step',
      expect.objectContaining({
        method: 'POST',
        body: expect.stringContaining('"array":[10,20]'),
      }),
    );
  });

  it('renders GraphRenderer for Dijkstra and accepts custom weighted graph input', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'dijkstra',
              name: "Dijkstra's Shortest Path",
              category: 'GRAPH',
              priorityTier: 'P2',
              timeComplexity: 'O((V + E) log V)',
              spaceComplexity: 'O(V + E)',
              isDsLab: false,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/dijkstra') {
        return new Response(
          JSON.stringify({
            slug: 'dijkstra',
            name: "Dijkstra's Shortest Path",
            category: 'GRAPH',
            priorityTier: 'P2',
            description: 'Shortest path',
            timeComplexity: 'O((V + E) log V)',
            spaceComplexity: 'O(V + E)',
            referenceJavaCode: 'void dijkstra() {}',
            defaultInput: {
              graphInput: {
                start: 0,
                edges: [
                  [0, 1, 4],
                  [0, 2, 1],
                ],
              },
            },
            maxInputSize: 20,
            isDsLab: false,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/dijkstra/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'dijkstra',
            referenceJavaCode: 'void dijkstra() {}',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: {
                  nodes: [0, 1, 2],
                  edges: [
                    { from: 0, to: 1, weight: 4 },
                    { from: 0, to: 2, weight: 1 },
                  ],
                  visited: [0, 2, 1],
                  frontier: [],
                  activeNode: null,
                  distances: { '0': 0, '1': 4, '2': 1 },
                },
                variables: { distances: { 0: 0, 1: 4, 2: 1 } },
                explanation: 'Dijkstra shortest paths complete',
                metrics: { comparisons: 2, swaps: 2, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/dijkstra']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByTestId('graph-svg')).toBeInTheDocument();
    expect(screen.getByText(/Shortest Distances/i)).toBeInTheDocument();

    const edgeInput = screen.getByLabelText(/Graph Edges/i);
    fireEvent.change(edgeInput, { target: { value: '0-1:2, 1-2:3' } });
    fireEvent.click(screen.getByRole('button', { name: /Apply Input/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/algorithms/dijkstra/trace',
        expect.objectContaining({
          body: expect.stringContaining('"edges":[[0,1,2],[1,2,3]]'),
        }),
      );
    });
  });
});
