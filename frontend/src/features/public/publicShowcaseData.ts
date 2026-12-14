import type {
  AlgorithmSummary,
  PublicShowcaseResponse,
  PublicTracePreviewRequest,
  TraceResponse,
} from '@/types/api';

export function isValidShowcaseResponse(payload: unknown): payload is PublicShowcaseResponse {
  if (!payload || typeof payload !== 'object') {
    return false;
  }
  const candidate = payload as Partial<PublicShowcaseResponse>;
  return (
    typeof candidate.totalAlgorithms === 'number' &&
    typeof candidate.liveTraceCount === 'number' &&
    typeof candidate.categoryCount === 'number' &&
    typeof candidate.courseCount === 'number' &&
    typeof candidate.lessonCount === 'number' &&
    typeof candidate.challengeCount === 'number' &&
    typeof candidate.ragDocumentCount === 'number' &&
    Array.isArray(candidate.featuredSlugs) &&
    Array.isArray(candidate.algorithms) &&
    Array.isArray(candidate.courses)
  );
}

export type ShowcaseSlug =
  'bubble-sort' | 'kmp-pattern-matching' | 'zero-one-knapsack' | 'n-queens';

export interface ShowcasePlaygroundMetaItem {
  slug: ShowcaseSlug;
  label: string;
  shortDesc: string;
  categoryBadge: string;
  defaultInputs: Omit<PublicTracePreviewRequest, 'slug'>;
}

export const SHOWCASE_PLAYGROUND_META: readonly ShowcasePlaygroundMetaItem[] = [
  {
    slug: 'bubble-sort',
    label: 'Bubble Sort',
    shortDesc: 'Adjacent comparison sort with early-exit pass detection',
    categoryBadge: 'Sorting · Array',
    defaultInputs: {
      arrayInput: [5, 1, 4, 2, 8],
    },
  },
  {
    slug: 'kmp-pattern-matching',
    label: 'KMP String',
    shortDesc: 'Linear-time substring scan using the LPS prefix table',
    categoryBadge: 'Strings · LPS',
    defaultInputs: {
      textInput: 'ababcabcabababd',
      patternInput: 'ababd',
    },
  },
  {
    slug: 'zero-one-knapsack',
    label: '0/1 Knapsack',
    shortDesc: '2D dynamic programming table with optimal item reconstruction',
    categoryBadge: '2D DP · Table',
    defaultInputs: {
      arrayInput: [1, 3, 4, 5],
      valuesInput: [1, 4, 5, 7],
      targetValue: 7,
    },
  },
  {
    slug: 'n-queens',
    label: 'N-Queens',
    shortDesc: 'Constraint backtracking across rows and diagonals on an N × N board',
    categoryBadge: 'Backtracking · Board',
    defaultInputs: {
      targetValue: 4,
    },
  },
];

const FALLBACK_ALGORITHMS: AlgorithmSummary[] = [
  {
    slug: 'linear-search',
    name: 'Linear Search',
    category: 'ARRAYS_TECHNIQUES',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'binary-search',
    name: 'Binary Search',
    category: 'ARRAYS_TECHNIQUES',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(log n)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 2,
  },
  {
    slug: 'two-pointers',
    name: 'Two Pointers',
    category: 'ARRAYS_TECHNIQUES',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 7,
  },
  {
    slug: 'bubble-sort',
    name: 'Bubble Sort',
    category: 'SORTING',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'Best: O(n), Avg: O(n^2), Worst: O(n^2)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: true,
    stable: true,
    displayOrder: 1,
  },
  {
    slug: 'merge-sort',
    name: 'Merge Sort',
    category: 'SORTING',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'Best: O(n log n), Avg: O(n log n), Worst: O(n log n)',
    spaceComplexity: 'O(n)',
    isDsLab: false,
    traceSupported: true,
    stable: true,
    displayOrder: 4,
  },
  {
    slug: 'quick-sort',
    name: 'Quick Sort',
    category: 'SORTING',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'Best: O(n log n), Avg: O(n log n), Worst: O(n^2)',
    spaceComplexity: 'O(log n)',
    isDsLab: false,
    traceSupported: true,
    stable: false,
    displayOrder: 5,
  },
  {
    slug: 'bucket-sort',
    name: 'Bucket Sort',
    category: 'SORTING',
    subCategory: null,
    priorityTier: 'P2',
    timeComplexity: 'Best: O(n + k), Avg: O(n + k), Worst: O(n^2)',
    spaceComplexity: 'O(n + k)',
    isDsLab: false,
    traceSupported: false,
    stable: true,
    displayOrder: 9,
  },
  {
    slug: 'naive-pattern-matching',
    name: 'Naive Pattern Matching',
    category: 'STRINGS',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n * m)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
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
  {
    slug: 'rabin-karp',
    name: 'Rabin-Karp',
    category: 'STRINGS',
    subCategory: null,
    priorityTier: 'P1',
    timeComplexity: 'O(n + m) avg, O(nm) worst',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 3,
  },
  {
    slug: 'linked-list-traversal',
    name: 'Traversal',
    category: 'LINKED_LIST',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'linked-list',
    name: 'Singly Linked List',
    category: 'LINKED_LIST',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(1) head, O(n) tail/search',
    spaceComplexity: 'O(n)',
    isDsLab: true,
    traceSupported: true,
    stable: null,
    displayOrder: 2,
  },
  {
    slug: 'stack',
    name: 'Stack (LIFO)',
    category: 'STACK_QUEUE',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(1)',
    spaceComplexity: 'O(n)',
    isDsLab: true,
    traceSupported: true,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'queue',
    name: 'Queue (FIFO)',
    category: 'STACK_QUEUE',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(1)',
    spaceComplexity: 'O(n)',
    isDsLab: true,
    traceSupported: true,
    stable: null,
    displayOrder: 2,
  },
  {
    slug: 'circular-queue',
    name: 'Circular Queue',
    category: 'STACK_QUEUE',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(1)',
    spaceComplexity: 'O(k)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 3,
  },
  {
    slug: 'binary-tree-inorder',
    name: 'Inorder Traversal (Recursive/Iterative)',
    category: 'TREE',
    subCategory: '6.1 Binary Tree',
    priorityTier: 'P0',
    timeComplexity: 'O(n)',
    spaceComplexity: 'O(h)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'bst',
    name: 'Binary Search Tree (BST)',
    category: 'TREE',
    subCategory: '6.2 Binary Search Tree (BST)',
    priorityTier: 'P0',
    timeComplexity: 'O(h) avg O(log n)',
    spaceComplexity: 'O(n)',
    isDsLab: true,
    traceSupported: true,
    stable: null,
    displayOrder: 14,
  },
  {
    slug: 'avl',
    name: 'AVL Balanced Tree',
    category: 'TREE',
    subCategory: '6.3 Advanced Trees',
    priorityTier: 'P1',
    timeComplexity: 'O(log n)',
    spaceComplexity: 'O(n)',
    isDsLab: true,
    traceSupported: true,
    stable: null,
    displayOrder: 21,
  },
  {
    slug: 'bfs',
    name: 'Breadth-First Search (BFS)',
    category: 'GRAPH',
    subCategory: '7.1 Traversal',
    priorityTier: 'P0',
    timeComplexity: 'O(V + E)',
    spaceComplexity: 'O(V)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'dfs',
    name: 'Depth-First Search (DFS)',
    category: 'GRAPH',
    subCategory: '7.1 Traversal',
    priorityTier: 'P0',
    timeComplexity: 'O(V + E)',
    spaceComplexity: 'O(V)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 2,
  },
  {
    slug: 'dijkstra',
    name: "Dijkstra's Shortest Path",
    category: 'GRAPH',
    subCategory: '7.2 Shortest Path',
    priorityTier: 'P0',
    timeComplexity: 'O((V + E) log V)',
    spaceComplexity: 'O(V)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 4,
  },
  {
    slug: 'fibonacci-dp',
    name: 'Fibonacci (DP)',
    category: 'DYNAMIC_PROGRAMMING',
    subCategory: '8.1 1D DP',
    priorityTier: 'P0',
    timeComplexity: 'O(n)',
    spaceComplexity: 'O(n) or O(1)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'climbing-stairs',
    name: 'Climbing Stairs',
    category: 'DYNAMIC_PROGRAMMING',
    subCategory: '8.1 1D DP',
    priorityTier: 'P0',
    timeComplexity: 'O(n)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 2,
  },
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
    slug: 'activity-selection',
    name: 'Activity Selection',
    category: 'GREEDY',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n log n)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'fractional-knapsack',
    name: 'Fractional Knapsack',
    category: 'GREEDY',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n log n)',
    spaceComplexity: 'O(n)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 2,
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
  {
    slug: 'permutations',
    name: 'Permutations',
    category: 'BACKTRACKING',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n * n!)',
    spaceComplexity: 'O(n)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 4,
  },
  {
    slug: 'sudoku-solver',
    name: 'Sudoku Solver',
    category: 'BACKTRACKING',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(9^m) worst',
    spaceComplexity: 'O(m)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 2,
  },
  {
    slug: 'check-even-odd',
    name: 'Check Even/Odd',
    category: 'BIT_MANIPULATION',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(1)',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'euclidean-gcd',
    name: 'Euclidean GCD',
    category: 'MATHEMATICAL',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(log(min(a, b)))',
    spaceComplexity: 'O(1)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'sieve-of-eratosthenes',
    name: 'Sieve of Eratosthenes',
    category: 'MATHEMATICAL',
    subCategory: null,
    priorityTier: 'P0',
    timeComplexity: 'O(n log log n)',
    spaceComplexity: 'O(n)',
    isDsLab: false,
    traceSupported: true,
    stable: null,
    displayOrder: 4,
  },
  {
    slug: 'convex-hull-graham-scan',
    name: 'Convex Hull (Graham Scan)',
    category: 'COMPUTATIONAL_GEOMETRY',
    subCategory: null,
    priorityTier: 'P2',
    timeComplexity: 'O(n log n)',
    spaceComplexity: 'O(n)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'producer-consumer-blocking-queue',
    name: 'Producer-Consumer (BlockingQueue)',
    category: 'CONCURRENCY_ADVANCED',
    subCategory: null,
    priorityTier: 'P1',
    timeComplexity: 'O(1) per put/take',
    spaceComplexity: 'O(capacity)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 1,
  },
  {
    slug: 'thread-pool-executor-service',
    name: 'Thread Pool (ExecutorService)',
    category: 'CONCURRENCY_ADVANCED',
    subCategory: null,
    priorityTier: 'P1',
    timeComplexity: 'O(tasks / threads)',
    spaceComplexity: 'O(threads + queue)',
    isDsLab: false,
    traceSupported: false,
    stable: null,
    displayOrder: 2,
  },
];

export const FALLBACK_SHOWCASE: PublicShowcaseResponse = {
  totalAlgorithms: 209,
  liveTraceCount: 39,
  categoryCount: 14,
  courseCount: 3,
  lessonCount: 21,
  challengeCount: 11,
  ragDocumentCount: 212,
  featuredSlugs: ['bubble-sort', 'kmp-pattern-matching', 'zero-one-knapsack', 'n-queens'],
  algorithms: FALLBACK_ALGORITHMS,
  courses: [
    {
      slug: 'java-dsa-foundations',
      title: 'Java Data Structures & Algorithms Foundations',
      description:
        'Master sorting, searching, linear data structures, trees, and graphs in Java 21.',
      difficulty: 'BEGINNER',
      topicCount: 2,
      lessonCount: 3,
    },
    {
      slug: 'java-dsa-core-structures',
      title: 'Java Core Structures & Graph Algorithms',
      description:
        'Master string pattern matching, linked lists, monotonic stacks, balanced trees, and weighted graph shortest paths in Java 21.',
      difficulty: 'INTERMEDIATE',
      topicCount: 3,
      lessonCount: 8,
    },
    {
      slug: 'java-dsa-algorithmic-paradigms',
      title: 'Java Algorithmic Paradigms & Advanced Topics',
      description:
        'Master 2D dynamic programming, greedy optimization, backtracking, bit manipulation, number theory, computational geometry, and Java concurrency.',
      difficulty: 'ADVANCED',
      topicCount: 3,
      lessonCount: 10,
    },
  ],
};

const BUBBLE_SORT_CODE = `public static void bubbleSort(int[] arr) {
    int n = arr.length;
    for (int i = 0; i < n - 1; i++) {
        boolean swapped = false;
        for (int j = 0; j < n - 1 - i; j++) {
            if (arr[j] > arr[j + 1]) {
                int temp = arr[j];
                arr[j] = arr[j + 1];
                arr[j + 1] = temp;
                swapped = true;
            }
        }
        if (!swapped) break;
    }
}`;

const KMP_CODE = `import java.util.ArrayList;
import java.util.List;

public static List<Integer> kmpSearch(String text, String pattern) {
    List<Integer> matches = new ArrayList<>();
    if (pattern.isEmpty()) {
        return matches;
    }
    int[] lps = buildLps(pattern);
    int i = 0, j = 0;
    while (i < text.length()) {
        if (text.charAt(i) == pattern.charAt(j)) {
            i++;
            j++;
            if (j == pattern.length()) {
                matches.add(i - j);
                j = lps[j - 1];
            }
        } else if (j > 0) {
            j = lps[j - 1];
        } else {
            i++;
        }
    }
    return matches;
}

private static int[] buildLps(String pattern) {
    int[] lps = new int[pattern.length()];
    int len = 0, i = 1;
    while (i < pattern.length()) {
        if (pattern.charAt(i) == pattern.charAt(len)) {
            lps[i++] = ++len;
        } else if (len > 0) {
            len = lps[len - 1];
        } else {
            lps[i++] = 0;
        }
    }
    return lps;
}`;

const KNAPSACK_CODE = `public static int knapsack01(int[] weights, int[] values, int capacity) {
    int n = weights.length;
    int[][] dp = new int[n + 1][capacity + 1];
    for (int i = 1; i <= n; i++) {
        for (int w = 0; w <= capacity; w++) {
            dp[i][w] = dp[i - 1][w];
            if (weights[i - 1] <= w) {
                dp[i][w] = Math.max(dp[i][w], dp[i - 1][w - weights[i - 1]] + values[i - 1]);
            }
        }
    }
    return dp[n][capacity];
}`;

const N_QUEENS_CODE = `import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public static List<List<String>> solveNQueens(int n) {
    List<List<String>> solutions = new ArrayList<>();
    char[][] board = new char[n][n];
    for (char[] row : board) {
        Arrays.fill(row, '.');
    }
    placeQueens(0, board, new boolean[n], new boolean[2 * n], new boolean[2 * n], solutions);
    return solutions;
}

private static void placeQueens(
        int row,
        char[][] board,
        boolean[] cols,
        boolean[] diag1,
        boolean[] diag2,
        List<List<String>> solutions) {
    int n = board.length;
    if (row == n) {
        List<String> res = new ArrayList<>(n);
        for (char[] r : board) {
            res.add(new String(r));
        }
        solutions.add(res);
        return;
    }
    for (int col = 0; col < n; col++) {
        int d1 = row - col + n, d2 = row + col;
        if (cols[col] || diag1[d1] || diag2[d2]) {
            continue;
        }
        board[row][col] = 'Q';
        cols[col] = diag1[d1] = diag2[d2] = true;
        placeQueens(row + 1, board, cols, diag1, diag2, solutions);
        board[row][col] = '.';
        cols[col] = diag1[d1] = diag2[d2] = false;
    }
}`;

const KNAPSACK_ROW_LABELS = [
  '0 (empty)',
  'I1 (w=1,v=1)',
  'I2 (w=3,v=4)',
  'I3 (w=4,v=5)',
  'I4 (w=5,v=7)',
];
const KNAPSACK_COL_LABELS = ['0', '1', '2', '3', '4', '5', '6', '7'];

const FALLBACK_TRACES: Record<ShowcaseSlug, TraceResponse> = {
  'bubble-sort': {
    algorithmSlug: 'bubble-sort',
    referenceJavaCode: BUBBLE_SORT_CODE,
    totalSteps: 8,
    steps: [
      {
        stepIndex: 0,
        operationType: 'HIGHLIGHT',
        activeLine: 2,
        stateSnapshot: {
          array: [5, 1, 4, 2, 8],
          activeIndices: [],
          sortedIndices: [],
          pivotIndex: null,
        },
        variables: { n: 5 },
        explanation: 'Initialize array length n = 5',
        metrics: { comparisons: 0, swaps: 0, steps: 1 },
      },
      {
        stepIndex: 1,
        operationType: 'COMPARE',
        activeLine: 6,
        stateSnapshot: {
          array: [5, 1, 4, 2, 8],
          activeIndices: [0, 1],
          sortedIndices: [],
          pivotIndex: null,
        },
        variables: { i: 0, j: 0, left: 5, right: 1 },
        explanation: 'Compare arr[0]=5 and arr[1]=1',
        metrics: { comparisons: 1, swaps: 0, steps: 2 },
      },
      {
        stepIndex: 2,
        operationType: 'SWAP',
        activeLine: 8,
        stateSnapshot: {
          array: [1, 5, 4, 2, 8],
          activeIndices: [0, 1],
          sortedIndices: [],
          pivotIndex: null,
        },
        variables: { i: 0, j: 0, swapped: true },
        explanation: 'Swap indices 0 and 1 so 1 moves before 5',
        metrics: { comparisons: 1, swaps: 1, steps: 3 },
      },
      {
        stepIndex: 3,
        operationType: 'COMPARE',
        activeLine: 6,
        stateSnapshot: {
          array: [1, 5, 4, 2, 8],
          activeIndices: [1, 2],
          sortedIndices: [],
          pivotIndex: null,
        },
        variables: { i: 0, j: 1, left: 5, right: 4 },
        explanation: 'Compare arr[1]=5 and arr[2]=4',
        metrics: { comparisons: 2, swaps: 1, steps: 4 },
      },
      {
        stepIndex: 4,
        operationType: 'SWAP',
        activeLine: 8,
        stateSnapshot: {
          array: [1, 4, 5, 2, 8],
          activeIndices: [1, 2],
          sortedIndices: [],
          pivotIndex: null,
        },
        variables: { i: 0, j: 1, swapped: true },
        explanation: 'Swap indices 1 and 2',
        metrics: { comparisons: 2, swaps: 2, steps: 5 },
      },
      {
        stepIndex: 5,
        operationType: 'SWAP',
        activeLine: 8,
        stateSnapshot: {
          array: [1, 4, 2, 5, 8],
          activeIndices: [2, 3],
          sortedIndices: [4],
          pivotIndex: null,
        },
        variables: { i: 0, j: 2, swapped: true },
        explanation: 'Swap indices 2 and 3; 8 is settled at index 4',
        metrics: { comparisons: 3, swaps: 3, steps: 6 },
      },
      {
        stepIndex: 6,
        operationType: 'SWAP',
        activeLine: 8,
        stateSnapshot: {
          array: [1, 2, 4, 5, 8],
          activeIndices: [1, 2],
          sortedIndices: [3, 4],
          pivotIndex: null,
        },
        variables: { i: 1, j: 1, swapped: true },
        explanation: 'Pass 2 swaps indices 1 and 2 to place 4 and 5 in order',
        metrics: { comparisons: 5, swaps: 4, steps: 7 },
      },
      {
        stepIndex: 7,
        operationType: 'DONE',
        activeLine: 15,
        stateSnapshot: {
          array: [1, 2, 4, 5, 8],
          activeIndices: [],
          sortedIndices: [0, 1, 2, 3, 4],
          pivotIndex: null,
        },
        variables: { n: 5 },
        explanation: 'Bubble Sort complete',
        metrics: { comparisons: 7, swaps: 4, steps: 8 },
      },
    ],
  },
  'kmp-pattern-matching': {
    algorithmSlug: 'kmp-pattern-matching',
    referenceJavaCode: KMP_CODE,
    totalSteps: 7,
    steps: [
      {
        stepIndex: 0,
        operationType: 'HIGHLIGHT',
        activeLine: 29,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: -1,
          patternIndex: 0,
          patternOffset: 0,
          matchedIndices: [],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { phase: 'BUILD_LPS', len: 0, i: 1 },
        explanation: 'Precompute LPS prefix table [0, 0, 1, 2, 0] for pattern "ababd"',
        metrics: { comparisons: 0, swaps: 0, steps: 1 },
      },
      {
        stepIndex: 1,
        operationType: 'COMPARE',
        activeLine: 12,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: 4,
          patternIndex: 4,
          patternOffset: 0,
          matchedIndices: [],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { phase: 'SEARCH', i: 4, j: 4, offset: 0, textChar: 'c', patternChar: 'd' },
        explanation: "Compare text[4]='c' with pattern[4]='d' (offset=0)",
        metrics: { comparisons: 5, swaps: 0, steps: 2 },
      },
      {
        stepIndex: 2,
        operationType: 'HIGHLIGHT',
        activeLine: 20,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: 4,
          patternIndex: 2,
          patternOffset: 2,
          matchedIndices: [],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { phase: 'SEARCH', i: 4, j: 2, offset: 2 },
        explanation: 'Mismatch after partial match; shift pattern using lps[3] to j=2 (offset=2)',
        metrics: { comparisons: 5, swaps: 0, steps: 3 },
      },
      {
        stepIndex: 3,
        operationType: 'COMPARE',
        activeLine: 12,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: 10,
          patternIndex: 0,
          patternOffset: 10,
          matchedIndices: [],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { phase: 'SEARCH', i: 10, j: 0, offset: 10, textChar: 'a', patternChar: 'a' },
        explanation: "Compare text[10]='a' with pattern[0]='a' (offset=10)",
        metrics: { comparisons: 12, swaps: 0, steps: 4 },
      },
      {
        stepIndex: 4,
        operationType: 'COMPARE',
        activeLine: 12,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: 13,
          patternIndex: 3,
          patternOffset: 10,
          matchedIndices: [],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { phase: 'SEARCH', i: 13, j: 3, offset: 10, textChar: 'b', patternChar: 'b' },
        explanation: "Compare text[13]='b' with pattern[3]='b' (offset=10)",
        metrics: { comparisons: 15, swaps: 0, steps: 5 },
      },
      {
        stepIndex: 5,
        operationType: 'FOUND',
        activeLine: 16,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: 14,
          patternIndex: 4,
          patternOffset: 10,
          matchedIndices: [10],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { phase: 'SEARCH', matchIndex: 10, nextJ: 0, matches: [10] },
        explanation: 'Match found at index 10; shift j to lps[4] = 0',
        metrics: { comparisons: 16, swaps: 0, steps: 6 },
      },
      {
        stepIndex: 6,
        operationType: 'DONE',
        activeLine: 25,
        stateSnapshot: {
          text: 'ababcabcabababd',
          pattern: 'ababd',
          textIndex: -1,
          patternIndex: -1,
          patternOffset: 10,
          matchedIndices: [10],
          auxArray: [0, 0, 1, 2, 0],
          auxLabel: 'LPS',
        },
        variables: { matches: [10], matchCount: 1 },
        explanation: 'KMP search complete: found 1 match(es)',
        metrics: { comparisons: 16, swaps: 0, steps: 7 },
      },
    ],
  },
  'zero-one-knapsack': {
    algorithmSlug: 'zero-one-knapsack',
    referenceJavaCode: KNAPSACK_CODE,
    totalSteps: 7,
    steps: [
      {
        stepIndex: 0,
        operationType: 'HIGHLIGHT',
        activeLine: 3,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: [0, 0],
          dependencyCells: [],
          highlightedCells: [],
          mode: 'FILL',
        },
        variables: { n: 4, capacity: 7, mode: 'FILL' },
        explanation: 'Initialize (5 x 8) 0/1 Knapsack DP table with 0s',
        metrics: { comparisons: 0, swaps: 0, steps: 1 },
      },
      {
        stepIndex: 1,
        operationType: 'ASSIGN',
        activeLine: 8,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 1, 1, 1, 1, 1, 1, 1],
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: [1, 1],
          dependencyCells: [
            [0, 1],
            [0, 0],
          ],
          highlightedCells: [],
          mode: 'FILL',
        },
        variables: { i: 1, w: 1, weight: 1, value: 1, excludeVal: 0, includeVal: 1, cellValue: 1 },
        explanation: 'Item 1 (w=1, v=1) fits in w=1: max(0, 1) = 1',
        metrics: { comparisons: 2, swaps: 0, steps: 2 },
      },
      {
        stepIndex: 2,
        operationType: 'ASSIGN',
        activeLine: 8,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 1, 1, 1, 1, 1, 1, 1],
            [0, 1, 1, 4, 5, 5, 5, 5],
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 0, 0, 0, 0, 0, 0, 0],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: [2, 4],
          dependencyCells: [
            [1, 4],
            [1, 1],
          ],
          highlightedCells: [],
          mode: 'FILL',
        },
        variables: { i: 2, w: 4, weight: 3, value: 4, excludeVal: 1, includeVal: 5, cellValue: 5 },
        explanation: 'Item 2 (w=3, v=4) fits in w=4: max(1, 5) = 5',
        metrics: { comparisons: 13, swaps: 0, steps: 3 },
      },
      {
        stepIndex: 3,
        operationType: 'ASSIGN',
        activeLine: 8,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 1, 1, 1, 1, 1, 1, 1],
            [0, 1, 1, 4, 5, 5, 5, 5],
            [0, 1, 1, 4, 5, 6, 6, 9],
            [0, 0, 0, 0, 0, 0, 0, 0],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: [3, 7],
          dependencyCells: [
            [2, 7],
            [2, 3],
          ],
          highlightedCells: [],
          mode: 'FILL',
        },
        variables: { i: 3, w: 7, weight: 4, value: 5, excludeVal: 5, includeVal: 9, cellValue: 9 },
        explanation: 'Item 3 (w=4, v=5) fits in w=7: max(5, 9) = 9',
        metrics: { comparisons: 24, swaps: 0, steps: 4 },
      },
      {
        stepIndex: 4,
        operationType: 'ASSIGN',
        activeLine: 8,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 1, 1, 1, 1, 1, 1, 1],
            [0, 1, 1, 4, 5, 5, 5, 5],
            [0, 1, 1, 4, 5, 6, 6, 9],
            [0, 1, 1, 4, 5, 7, 8, 9],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: [4, 7],
          dependencyCells: [
            [3, 7],
            [3, 2],
          ],
          highlightedCells: [],
          mode: 'FILL',
        },
        variables: { i: 4, w: 7, weight: 5, value: 7, excludeVal: 9, includeVal: 8, cellValue: 9 },
        explanation: 'Item 4 (w=5, v=7) fits in w=7: max(9, 8) = 9',
        metrics: { comparisons: 32, swaps: 0, steps: 5 },
      },
      {
        stepIndex: 5,
        operationType: 'HIGHLIGHT',
        activeLine: 12,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 1, 1, 1, 1, 1, 1, 1],
            [0, 1, 1, 4, 5, 5, 5, 5],
            [0, 1, 1, 4, 5, 6, 6, 9],
            [0, 1, 1, 4, 5, 7, 8, 9],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: [3, 7],
          dependencyCells: [[2, 3]],
          highlightedCells: [
            [4, 7],
            [3, 7],
          ],
          mode: 'RECONSTRUCT',
        },
        variables: { row: 3, remainingCapacity: 7, selectedItem: 3, selectedItems: [3] },
        explanation: 'Reconstruct: item 3 (w=4, v=5) was selected; remaining capacity = 3',
        metrics: { comparisons: 32, swaps: 0, steps: 6 },
      },
      {
        stepIndex: 6,
        operationType: 'DONE',
        activeLine: 12,
        stateSnapshot: {
          grid: [
            [0, 0, 0, 0, 0, 0, 0, 0],
            [0, 1, 1, 1, 1, 1, 1, 1],
            [0, 1, 1, 4, 5, 5, 5, 5],
            [0, 1, 1, 4, 5, 6, 6, 9],
            [0, 1, 1, 4, 5, 7, 8, 9],
          ],
          rowLabels: KNAPSACK_ROW_LABELS,
          colLabels: KNAPSACK_COL_LABELS,
          activeCell: null,
          dependencyCells: [],
          highlightedCells: [
            [4, 7],
            [3, 7],
            [2, 3],
            [1, 0],
            [0, 0],
          ],
          mode: 'DONE',
        },
        variables: { maxProfit: 9, capacity: 7, n: 4, selectedItems: [2, 3] },
        explanation: '0/1 Knapsack complete: maxProfit = 9, selectedItems = [2, 3]',
        metrics: { comparisons: 32, swaps: 0, steps: 7 },
      },
    ],
  },
  'n-queens': {
    algorithmSlug: 'n-queens',
    referenceJavaCode: N_QUEENS_CODE,
    totalSteps: 7,
    steps: [
      {
        stepIndex: 0,
        operationType: 'HIGHLIGHT',
        activeLine: 7,
        stateSnapshot: {
          board: [
            [0, 0, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
          ],
          row: 0,
          col: 0,
          conflicts: [],
          solutionsCount: 0,
        },
        variables: { n: 4, row: 0, solutionsCount: 0 },
        explanation: 'Initialize empty 4x4 chessboard for N-Queens search',
        metrics: { comparisons: 0, swaps: 0, steps: 1 },
      },
      {
        stepIndex: 1,
        operationType: 'ASSIGN',
        activeLine: 36,
        stateSnapshot: {
          board: [
            [0, 1, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
          ],
          row: 0,
          col: 1,
          conflicts: [],
          solutionsCount: 0,
        },
        variables: { row: 0, col: 1, action: 'PLACE' },
        explanation: 'Place queen at row 0, col 1',
        metrics: { comparisons: 2, swaps: 0, steps: 2 },
      },
      {
        stepIndex: 2,
        operationType: 'COMPARE',
        activeLine: 33,
        stateSnapshot: {
          board: [
            [0, 1, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
          ],
          row: 1,
          col: 1,
          conflicts: [[0, 1]],
          solutionsCount: 0,
        },
        variables: { row: 1, col: 1, conflictCount: 1 },
        explanation: 'Square (1, 1) is attacked by queen at (0, 1); skip column',
        metrics: { comparisons: 4, swaps: 0, steps: 3 },
      },
      {
        stepIndex: 3,
        operationType: 'ASSIGN',
        activeLine: 36,
        stateSnapshot: {
          board: [
            [0, 1, 0, 0],
            [0, 0, 0, 1],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
          ],
          row: 1,
          col: 3,
          conflicts: [],
          solutionsCount: 0,
        },
        variables: { row: 1, col: 3, action: 'PLACE' },
        explanation: 'Place queen at row 1, col 3 (no conflicts)',
        metrics: { comparisons: 6, swaps: 0, steps: 4 },
      },
      {
        stepIndex: 4,
        operationType: 'ASSIGN',
        activeLine: 36,
        stateSnapshot: {
          board: [
            [0, 1, 0, 0],
            [0, 0, 0, 1],
            [1, 0, 0, 0],
            [0, 0, 0, 0],
          ],
          row: 2,
          col: 0,
          conflicts: [],
          solutionsCount: 0,
        },
        variables: { row: 2, col: 0, action: 'PLACE' },
        explanation: 'Place queen at row 2, col 0',
        metrics: { comparisons: 7, swaps: 0, steps: 5 },
      },
      {
        stepIndex: 5,
        operationType: 'FOUND',
        activeLine: 28,
        stateSnapshot: {
          board: [
            [0, 1, 0, 0],
            [0, 0, 0, 1],
            [1, 0, 0, 0],
            [0, 0, 1, 0],
          ],
          row: 3,
          col: 2,
          conflicts: [],
          solutionsCount: 1,
        },
        variables: { n: 4, solutionsCount: 1, action: 'FOUND' },
        explanation: 'Found N-Queens solution #1 by placing final queen at (3, 2)',
        metrics: { comparisons: 10, swaps: 0, steps: 6 },
      },
      {
        stepIndex: 6,
        operationType: 'DONE',
        activeLine: 12,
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
        variables: { n: 4, solutionsCount: 2, found: true },
        explanation: 'N-Queens complete for n=4: found 2 solution(s)',
        metrics: { comparisons: 16, swaps: 0, steps: 7 },
      },
    ],
  },
};

export function getFallbackPlaygroundTrace(slug: ShowcaseSlug): TraceResponse {
  return FALLBACK_TRACES[slug];
}
