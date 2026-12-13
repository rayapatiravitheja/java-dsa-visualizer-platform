import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useNavigate } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AiTutorProvider } from '@/features/ai-tutor/AiTutorContext';
import { JavaSandboxPage } from '@/features/sandbox/JavaSandboxPage';
import { wrapSnippetForSandbox } from '@/features/visualizer/algorithmCategories';
import { VisualizerPage } from '@/features/visualizer/VisualizerPage';
import { ThemeProvider } from '@/shared/theme/ThemeContext';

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
              subCategory: null,
              priorityTier: 'P0',
              timeComplexity: 'O(n^2)',
              spaceComplexity: 'O(1)',
              isDsLab: false,
              traceSupported: true,
              stable: true,
              displayOrder: 1,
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
            subCategory: null,
            priorityTier: 'P0',
            description: 'Adjacent comparison sort',
            timeComplexity: 'O(n^2)',
            spaceComplexity: 'O(1)',
            referenceJavaCode: 'void sort(int[] a) {\n  int n = a.length;\n}',
            defaultInput: { arrayInput: [5, 1, 4] },
            maxInputSize: 30,
            isDsLab: false,
            traceSupported: true,
            stable: true,
            javaNote: null,
            displayOrder: 1,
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
              subCategory: '6.3 Advanced Trees',
              priorityTier: 'P1',
              timeComplexity: 'O(log n)',
              spaceComplexity: 'O(n)',
              isDsLab: true,
              traceSupported: true,
              stable: null,
              displayOrder: 2,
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
            subCategory: '6.3 Advanced Trees',
            priorityTier: 'P1',
            description: 'Min binary heap',
            timeComplexity: 'O(log n)',
            spaceComplexity: 'O(n)',
            referenceJavaCode: 'void insertMinHeap() {}',
            defaultInput: { arrayInput: [20, 10] },
            maxInputSize: 30,
            isDsLab: true,
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 2,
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
              subCategory: '7.2 Shortest Path',
              priorityTier: 'P2',
              timeComplexity: 'O((V + E) log V)',
              spaceComplexity: 'O(V + E)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 1,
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
            subCategory: '7.2 Shortest Path',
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
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 1,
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

  it('renders 14-category browser and grouped selector, and filters by search, Live Trace Only, and subCategory', async () => {
    const catalog = [
      {
        slug: 'kadane-algorithm',
        name: "Kadane's Algorithm",
        category: 'ARRAYS_TECHNIQUES',
        subCategory: null,
        priorityTier: 'P0',
        timeComplexity: 'O(n)',
        spaceComplexity: 'O(1)',
        isDsLab: false,
        traceSupported: true,
        stable: null,
        displayOrder: 4,
      },
      {
        slug: 'tim-sort',
        name: 'Tim Sort (Java Arrays.sort for objects)',
        category: 'SORTING',
        subCategory: null,
        priorityTier: 'P1',
        timeComplexity: 'Best O(n) | Avg O(n log n) | Worst O(n log n)',
        spaceComplexity: 'O(n)',
        isDsLab: false,
        traceSupported: false,
        stable: true,
        displayOrder: 11,
      },
      {
        slug: 'bst',
        name: 'Binary Search Tree',
        category: 'TREE',
        subCategory: '6.2 Binary Search Tree (BST)',
        priorityTier: 'P1',
        timeComplexity: 'O(h)',
        spaceComplexity: 'O(n)',
        isDsLab: true,
        traceSupported: true,
        stable: null,
        displayOrder: 1,
      },
      {
        slug: 'completable-future',
        name: 'CompletableFuture',
        category: 'CONCURRENCY_ADVANCED',
        subCategory: null,
        priorityTier: 'P2',
        timeComplexity: 'Async',
        spaceComplexity: 'O(1)',
        isDsLab: false,
        traceSupported: false,
        stable: null,
        displayOrder: 4,
      },
    ];

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(JSON.stringify(catalog), { status: 200 });
      }
      if (url === '/api/v1/algorithms/kadane-algorithm') {
        return new Response(
          JSON.stringify({
            ...catalog[0],
            description: 'Maximum subarray sum.',
            referenceJavaCode: 'int kadane(int[] a) { return 0; }',
            defaultInput: { arrayInput: [-2, 1, -3, 4] },
            maxInputSize: 30,
            javaNote: null,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/kadane-algorithm/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'kadane-algorithm',
            referenceJavaCode: 'int kadane(int[] a) { return 0; }',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: { array: [-2, 1, -3, 4], activeIndices: [3], sortedIndices: [] },
                variables: { maxSum: 4 },
                explanation: 'Max subarray sum is 4',
                metrics: { comparisons: 3, swaps: 0, steps: 1 },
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
        <MemoryRouter initialEntries={['/visualizer/kadane-algorithm']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByText('Max subarray sum is 4')).toBeInTheDocument();

    const select = screen.getByLabelText(/Algorithm \/ Structure/i);
    await waitFor(() => {
      const optgroupLabels = Array.from(select.querySelectorAll('optgroup')).map((g) => g.label);
      expect(optgroupLabels).toContain('Category 1: Arrays & Basic Techniques');
      expect(optgroupLabels).toContain('Category 2: Sorting Algorithms');
      expect(optgroupLabels).toContain('Category 14: Concurrency & Advanced (Bonus)');
    });

    fireEvent.click(screen.getByRole('button', { name: /Browse Categories \(14\)/i }));

    const browser = await screen.findByTestId('algorithm-catalog-browser');
    expect(within(browser).getByText('Category 1: Arrays & Basic Techniques')).toBeInTheDocument();
    expect(within(browser).getByText('Category 2: Sorting Algorithms')).toBeInTheDocument();
    expect(
      within(browser).getByText('Category 14: Concurrency & Advanced (Bonus)'),
    ).toBeInTheDocument();
    expect(within(browser).getByText('6.2 Binary Search Tree (BST)')).toBeInTheDocument();

    fireEvent.click(within(browser).getByLabelText(/Live Trace Only/i));
    expect(within(browser).queryByText('CompletableFuture')).not.toBeInTheDocument();
    expect(within(browser).getByText('Binary Search Tree')).toBeInTheDocument();

    fireEvent.change(within(browser).getByLabelText(/Search algorithms/i), {
      target: { value: 'Binary' },
    });
    expect(within(browser).queryByText("Kadane's Algorithm")).not.toBeInTheDocument();
    expect(within(browser).getByText('Binary Search Tree')).toBeInTheDocument();
  });

  it('renders scalar N input without Custom Array Input for fibonacci-dp and Window Size (k) for sliding-window-fixed', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'fibonacci-dp',
              name: 'Fibonacci (DP)',
              category: 'DYNAMIC_PROGRAMMING',
              subCategory: '8.1 1D DP',
              priorityTier: 'P0',
              timeComplexity: 'O(n)',
              spaceComplexity: 'O(n)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 1,
            },
            {
              slug: 'sliding-window-fixed',
              name: 'Sliding Window (Fixed)',
              category: 'ARRAYS_TECHNIQUES',
              subCategory: null,
              priorityTier: 'P0',
              timeComplexity: 'O(n)',
              spaceComplexity: 'O(1)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 8,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/fibonacci-dp') {
        return new Response(
          JSON.stringify({
            slug: 'fibonacci-dp',
            name: 'Fibonacci (DP)',
            category: 'DYNAMIC_PROGRAMMING',
            subCategory: '8.1 1D DP',
            priorityTier: 'P0',
            description: 'Bottom-up Fibonacci',
            timeComplexity: 'O(n)',
            spaceComplexity: 'O(n)',
            referenceJavaCode: 'int fib(int n) { return n; }',
            defaultInput: { targetValue: 8 },
            maxInputSize: 20,
            isDsLab: false,
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 1,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/fibonacci-dp/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'fibonacci-dp',
            referenceJavaCode: 'int fib(int n) { return n; }',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: { array: [0, 1, 1, 2, 3, 5, 8, 13, 21], activeIndices: [8] },
                variables: { n: 8, result: 21 },
                explanation: 'Fibonacci(8) = 21',
                metrics: { comparisons: 0, swaps: 0, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/sliding-window-fixed') {
        return new Response(
          JSON.stringify({
            slug: 'sliding-window-fixed',
            name: 'Sliding Window (Fixed)',
            category: 'ARRAYS_TECHNIQUES',
            subCategory: null,
            priorityTier: 'P0',
            description: 'Fixed window sum',
            timeComplexity: 'O(n)',
            spaceComplexity: 'O(1)',
            referenceJavaCode: 'int maxSum(int[] arr, int k) { return 0; }',
            defaultInput: { arrayInput: [2, 1, 5, 1, 3, 2], targetValue: 3 },
            maxInputSize: 30,
            isDsLab: false,
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 8,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/sliding-window-fixed/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'sliding-window-fixed',
            referenceJavaCode: 'int maxSum(int[] arr, int k) { return 0; }',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: { array: [2, 1, 5, 1, 3, 2], activeIndices: [2, 3, 4] },
                variables: { k: 3, maxSum: 9 },
                explanation: 'Max window sum = 9',
                metrics: { comparisons: 3, swaps: 0, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    const { unmount } = render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/fibonacci-dp']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByText('Fibonacci(8) = 21')).toBeInTheDocument();
    expect(screen.queryByLabelText(/Custom Array Input/i)).not.toBeInTheDocument();
    const nInput = screen.getByLabelText(/^N$/i);
    expect(nInput).toHaveValue(8);
    fireEvent.change(nInput, { target: { value: '10' } });
    fireEvent.click(screen.getByRole('button', { name: /Apply Input/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/algorithms/fibonacci-dp/trace',
        expect.objectContaining({
          body: JSON.stringify({ targetValue: 10 }),
        }),
      );
    });

    unmount();

    render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/sliding-window-fixed']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByText('Max window sum = 9')).toBeInTheDocument();
    expect(screen.getByLabelText(/Custom Array Input/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Window Size \(k\)/i)).toHaveValue(3);
  });

  it('renders Java Reference mode for traceSupported=false without calling /trace and preserves code in Sandbox', async () => {
    const timSortCode =
      'public class Main {\n  public static void main(String[] args) {\n    System.out.println("TimSort");\n  }\n}';
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'tim-sort',
              name: 'Tim Sort (Java Arrays.sort for objects)',
              category: 'SORTING',
              subCategory: null,
              priorityTier: 'P1',
              timeComplexity: 'Best O(n) | Avg O(n log n) | Worst O(n log n)',
              spaceComplexity: 'O(n)',
              isDsLab: false,
              traceSupported: false,
              stable: true,
              displayOrder: 11,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/tim-sort') {
        return new Response(
          JSON.stringify({
            slug: 'tim-sort',
            name: 'Tim Sort (Java Arrays.sort for objects)',
            category: 'SORTING',
            subCategory: null,
            priorityTier: 'P1',
            description: 'Hybrid Merge + Insertion sort used by Java for Object arrays.',
            timeComplexity: 'Best O(n) | Avg O(n log n) | Worst O(n log n)',
            spaceComplexity: 'O(n)',
            referenceJavaCode: timSortCode,
            defaultInput: {},
            maxInputSize: 30,
            isDsLab: false,
            traceSupported: false,
            stable: true,
            javaNote:
              'Arrays.sort(int[]) -> Dual-Pivot QuickSort (primitives). Arrays.sort(Object[]) -> TimSort (stable).',
            displayOrder: 11,
          }),
          { status: 200 },
        );
      }
      if (url.startsWith('/api/v1/drafts')) {
        return new Response(
          JSON.stringify({
            contextType: 'SANDBOX',
            challengeId: null,
            sourceCode: 'public class Main { /* stale saved draft */ }',
            stdinPayload: '',
            updatedAt: null,
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <MemoryRouter initialEntries={['/visualizer/tim-sort']}>
            <Routes>
              <Route path="/visualizer/:slug" element={<VisualizerPage />} />
              <Route path="/sandbox" element={<JavaSandboxPage />} />
            </Routes>
          </MemoryRouter>
        </AiTutorProvider>
      </ThemeProvider>,
    );

    expect(
      await screen.findByText(/Hybrid Merge \+ Insertion sort used by Java for Object arrays\./i),
    ).toBeInTheDocument();
    expect(
      screen.getByText(/Arrays\.sort\(int\[\]\) -> Dual-Pivot QuickSort \(primitives\)\./i),
    ).toBeInTheDocument();
    expect(screen.getByText(/System\.out\.println\("TimSort"\)/i)).toBeInTheDocument();
    expect(screen.getByText('Stable')).toBeInTheDocument();

    expect(fetchMock).not.toHaveBeenCalledWith(
      '/api/v1/algorithms/tim-sort/trace',
      expect.anything(),
    );

    fireEvent.click(screen.getByRole('button', { name: /Try in Java Sandbox/i }));

    expect(await screen.findByLabelText(/Java 21 Source Code/i)).toHaveValue(timSortCode);
  });

  it('wraps unwrapped reference snippets into self-contained Main.java on Try in Java Sandbox and restores catalog browser on /visualizer', async () => {
    const unwrappedSnippet = [
      'import java.util.Arrays;',
      '',
      'public static void timSortDemo(int[] arr) {',
      '    Arrays.sort(arr);',
      '}',
    ].join('\n');

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'tim-sort',
              name: 'Tim Sort Demo',
              category: 'SORTING',
              subCategory: null,
              priorityTier: 'P1',
              timeComplexity: 'Best: O(n), Avg: O(n log n), Worst: O(n log n)',
              spaceComplexity: 'O(n)',
              isDsLab: false,
              traceSupported: false,
              stable: true,
              displayOrder: 11,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/tim-sort') {
        return new Response(
          JSON.stringify({
            slug: 'tim-sort',
            name: 'Tim Sort Demo',
            category: 'SORTING',
            subCategory: null,
            priorityTier: 'P1',
            description: 'Demo sorting reference.',
            timeComplexity: 'Best: O(n), Avg: O(n log n), Worst: O(n log n)',
            spaceComplexity: 'O(n)',
            referenceJavaCode: unwrappedSnippet,
            defaultInput: {},
            maxInputSize: 30,
            isDsLab: false,
            traceSupported: false,
            stable: true,
            javaNote: null,
            displayOrder: 11,
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <MemoryRouter initialEntries={['/visualizer/tim-sort']}>
            <Routes>
              <Route path="/visualizer" element={<VisualizerPage />} />
              <Route path="/visualizer/:slug" element={<VisualizerPage />} />
              <Route path="/sandbox" element={<JavaSandboxPage />} />
            </Routes>
          </MemoryRouter>
        </AiTutorProvider>
      </ThemeProvider>,
    );

    expect(await screen.findByText(/Demo sorting reference\./i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Try in Java Sandbox/i }));

    const editor = (await screen.findByLabelText(/Java 21 Source Code/i)) as HTMLTextAreaElement;
    expect(editor.value).toContain('import java.util.Arrays;');
    expect(editor.value).toContain('public class Main');
    expect(editor.value).toContain('public static void timSortDemo(int[] arr)');
    expect(editor.value).toContain('public static void main(String[] args)');
    expect(editor.value).toContain('Loaded: " + "Tim Sort Demo"');

    // Verify helper handles ListNode / TreeNode / already-wrapped Main.java directly
    const linkedWrapped = wrapSnippetForSandbox(
      'Reverse List',
      'public static ListNode rev(ListNode head) { return head; }',
    );
    expect(linkedWrapped).toContain('static class ListNode');
    expect(linkedWrapped).toContain('public class Main');

    const treeWrapped = wrapSnippetForSandbox(
      'Tree Height',
      'public static int h(TreeNode root) { return 0; }',
    );
    expect(treeWrapped).toContain('static class TreeNode');

    const alreadyMain = 'public class Main { public static void main(String[] a) {} }';
    expect(wrapSnippetForSandbox('Custom', alreadyMain)).toBe(alreadyMain);
  });

  it('re-opens catalog browser when navigating back to /visualizer from /visualizer/:slug', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'tim-sort',
              name: 'Tim Sort Demo',
              category: 'SORTING',
              subCategory: null,
              priorityTier: 'P1',
              timeComplexity: 'Best: O(n), Avg: O(n log n), Worst: O(n log n)',
              spaceComplexity: 'O(n)',
              isDsLab: false,
              traceSupported: false,
              stable: true,
              displayOrder: 11,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/tim-sort') {
        return new Response(
          JSON.stringify({
            slug: 'tim-sort',
            name: 'Tim Sort Demo',
            category: 'SORTING',
            subCategory: null,
            priorityTier: 'P1',
            description: 'Demo sorting reference.',
            timeComplexity: 'Best: O(n), Avg: O(n log n), Worst: O(n log n)',
            spaceComplexity: 'O(n)',
            referenceJavaCode: 'public static void timSortDemo(int[] arr) {}',
            defaultInput: {},
            maxInputSize: 30,
            isDsLab: false,
            traceSupported: false,
            stable: true,
            javaNote: null,
            displayOrder: 11,
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    function BackToDirectoryButton() {
      const navigate = useNavigate();
      return (
        <button type="button" onClick={() => navigate('/visualizer')}>
          Back to Directory
        </button>
      );
    }

    render(
      <ThemeProvider>
        <AiTutorProvider>
          <MemoryRouter initialEntries={['/visualizer/tim-sort']}>
            <BackToDirectoryButton />
            <Routes>
              <Route path="/visualizer" element={<VisualizerPage />} />
              <Route path="/visualizer/:slug" element={<VisualizerPage />} />
            </Routes>
          </MemoryRouter>
        </AiTutorProvider>
      </ThemeProvider>,
    );

    expect(await screen.findByText(/Demo sorting reference\./i)).toBeInTheDocument();
    expect(screen.queryByTestId('algorithm-catalog-browser')).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Back to Directory/i }));
    expect(await screen.findByTestId('algorithm-catalog-browser')).toBeInTheDocument();
  });

  it('renders StringPatternRenderer and submits textInput/patternInput for kmp-pattern-matching', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'kmp-pattern-matching',
              name: 'KMP (Knuth-Morris-Pratt)',
              category: 'STRINGS',
              subCategory: null,
              priorityTier: 'P0',
              timeComplexity: 'O(n + m)',
              spaceComplexity: 'O(m)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 2,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/kmp-pattern-matching') {
        return new Response(
          JSON.stringify({
            slug: 'kmp-pattern-matching',
            name: 'KMP (Knuth-Morris-Pratt)',
            category: 'STRINGS',
            subCategory: null,
            priorityTier: 'P0',
            description: 'Prefix-suffix pattern search.',
            timeComplexity: 'O(n + m)',
            spaceComplexity: 'O(m)',
            referenceJavaCode: 'void kmp(String text, String pattern) {}',
            defaultInput: { textInput: 'ababcababd', patternInput: 'ababd' },
            maxInputSize: 64,
            isDsLab: false,
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 2,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/kmp-pattern-matching/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'kmp-pattern-matching',
            referenceJavaCode: 'void kmp(String text, String pattern) {}',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'FOUND',
                activeLine: 1,
                stateSnapshot: {
                  text: 'ababcababd',
                  pattern: 'ababd',
                  textIndex: 9,
                  patternIndex: 4,
                  patternOffset: 5,
                  matchedIndices: [5],
                  auxArray: [0, 0, 1, 2, 0],
                  auxLabel: 'LPS',
                },
                variables: { matchIndex: 5 },
                explanation: 'Match found at index 5',
                metrics: { comparisons: 10, swaps: 0, steps: 1 },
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
        <MemoryRouter initialEntries={['/visualizer/kmp-pattern-matching']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByTestId('string-pattern-renderer')).toBeInTheDocument();
    expect(screen.getByText('LPS')).toBeInTheDocument();
    expect(screen.getByText('@5')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/^Text$/i), { target: { value: 'hellohello' } });
    fireEvent.change(screen.getByLabelText(/^Pattern$/i), { target: { value: 'llo' } });
    fireEvent.click(screen.getByRole('button', { name: /Apply Input/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/algorithms/kmp-pattern-matching/trace',
        expect.objectContaining({
          body: JSON.stringify({ textInput: 'hellohello', patternInput: 'llo' }),
        }),
      );
    });
  });

  it('renders DpGridRenderer with valuesInput for zero-one-knapsack and BacktrackingBoardRenderer for n-queens', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input);
      if (url === '/api/v1/algorithms') {
        return new Response(
          JSON.stringify([
            {
              slug: 'zero-one-knapsack',
              name: '0/1 Knapsack',
              category: 'DYNAMIC_PROGRAMMING',
              subCategory: '8.2 2D DP',
              priorityTier: 'P0',
              timeComplexity: 'O(n * W)',
              spaceComplexity: 'O(n * W)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 9,
            },
            {
              slug: 'n-queens',
              name: 'N-Queens',
              category: 'BACKTRACKING',
              subCategory: null,
              priorityTier: 'P0',
              timeComplexity: 'O(N!)',
              spaceComplexity: 'O(N^2)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 1,
            },
          ]),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/zero-one-knapsack') {
        return new Response(
          JSON.stringify({
            slug: 'zero-one-knapsack',
            name: '0/1 Knapsack',
            category: 'DYNAMIC_PROGRAMMING',
            subCategory: '8.2 2D DP',
            priorityTier: 'P0',
            description: '0/1 Knapsack DP',
            timeComplexity: 'O(n * W)',
            spaceComplexity: 'O(n * W)',
            referenceJavaCode: 'int knapsack01(int[] w, int[] v, int c) { return 0; }',
            defaultInput: { arrayInput: [1, 3], valuesInput: [2, 5], targetValue: 4 },
            maxInputSize: 8,
            isDsLab: false,
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 9,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/zero-one-knapsack/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'zero-one-knapsack',
            referenceJavaCode: 'int knapsack01(int[] w, int[] v, int c) { return 0; }',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: {
                  grid: [
                    [0, 0, 0, 0, 0],
                    [0, 2, 2, 2, 2],
                    [0, 2, 2, 5, 7],
                  ],
                  rowLabels: ['0 (empty)', 'I1 (w=1,v=2)', 'I2 (w=3,v=5)'],
                  colLabels: ['0', '1', '2', '3', '4'],
                  activeCell: [2, 4],
                  dependencyCells: [[1, 1]],
                  highlightedCells: [[2, 4]],
                  mode: 'DONE',
                },
                variables: { maxProfit: 7 },
                explanation: '0/1 Knapsack complete: maxProfit = 7',
                metrics: { comparisons: 10, swaps: 0, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/n-queens') {
        return new Response(
          JSON.stringify({
            slug: 'n-queens',
            name: 'N-Queens',
            category: 'BACKTRACKING',
            subCategory: null,
            priorityTier: 'P0',
            description: 'N-Queens backtracking',
            timeComplexity: 'O(N!)',
            spaceComplexity: 'O(N^2)',
            referenceJavaCode: 'void solveNQueens(int n) {}',
            defaultInput: { targetValue: 4 },
            maxInputSize: 6,
            isDsLab: false,
            traceSupported: true,
            stable: null,
            javaNote: null,
            displayOrder: 1,
          }),
          { status: 200 },
        );
      }
      if (url === '/api/v1/algorithms/n-queens/trace') {
        return new Response(
          JSON.stringify({
            algorithmSlug: 'n-queens',
            referenceJavaCode: 'void solveNQueens(int n) {}',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                operationType: 'DONE',
                activeLine: 1,
                stateSnapshot: {
                  board: [
                    [0, 1, 0, 0],
                    [0, 0, 0, 1],
                    [1, 0, 0, 0],
                    [0, 0, 1, 0],
                  ],
                  row: -1,
                  col: -1,
                  conflicts: [],
                  solutionsCount: 2,
                },
                variables: { n: 4, solutionsCount: 2 },
                explanation: 'N-Queens complete for n=4: found 2 solution(s)',
                metrics: { comparisons: 20, swaps: 4, steps: 1 },
              },
            ],
          }),
          { status: 200 },
        );
      }
      return new Response('{}', { status: 404 });
    });

    const { unmount } = render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/zero-one-knapsack']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByTestId('dp-grid-renderer')).toBeInTheDocument();
    expect(screen.getByLabelText(/Weights \(comma-separated\)/i)).toHaveValue('1, 3');
    expect(screen.getByLabelText(/Values \(comma-separated\)/i)).toHaveValue('2, 5');
    expect(screen.getByLabelText(/Capacity W/i)).toHaveValue(4);
    expect(screen.getByText('0–15')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Capacity W/i), { target: { value: '' } });
    fireEvent.click(screen.getByRole('button', { name: /Apply Input/i }));
    expect(
      await screen.findByText(/Enter a non-negative Capacity W between 0 and 15\./i),
    ).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Values \(comma-separated\)/i), {
      target: { value: '10, 20' },
    });
    fireEvent.change(screen.getByLabelText(/Capacity W/i), { target: { value: '5' } });
    fireEvent.click(screen.getByRole('button', { name: /Apply Input/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        '/api/v1/algorithms/zero-one-knapsack/trace',
        expect.objectContaining({
          body: JSON.stringify({ arrayInput: [1, 3], valuesInput: [10, 20], targetValue: 5 }),
        }),
      );
    });

    unmount();

    render(
      <AiTutorProvider>
        <MemoryRouter initialEntries={['/visualizer/n-queens']}>
          <Routes>
            <Route path="/visualizer/:slug" element={<VisualizerPage />} />
          </Routes>
        </MemoryRouter>
      </AiTutorProvider>,
    );

    expect(await screen.findByTestId('backtracking-renderer')).toBeInTheDocument();
    expect(screen.getByLabelText(/Board Size N/i)).toHaveValue(4);
    expect(screen.getAllByLabelText('Queen')).toHaveLength(4);
  });
});
