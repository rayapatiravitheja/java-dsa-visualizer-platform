import type { AlgorithmCategory } from '@/types/api';

export interface AlgorithmCategoryMeta {
  category: AlgorithmCategory;
  number: number;
  title: string;
  shortTitle: string;
  learningOrderHint: string;
}

export const ALGORITHM_CATEGORIES: readonly AlgorithmCategoryMeta[] = [
  {
    category: 'ARRAYS_TECHNIQUES',
    number: 1,
    title: 'Category 1: Arrays & Basic Techniques',
    shortTitle: 'Arrays & Techniques',
    learningOrderHint:
      'Step 1 • Foundations: Searching, Sliding Window, Two Pointers & Prefix Sums',
  },
  {
    category: 'SORTING',
    number: 2,
    title: 'Category 2: Sorting Algorithms',
    shortTitle: 'Sorting',
    learningOrderHint: 'Step 2 • Ordering: Comparison, Linear-Time & Hybrid Sorts',
  },
  {
    category: 'STRINGS',
    number: 3,
    title: 'Category 3: String Algorithms',
    shortTitle: 'Strings',
    learningOrderHint: 'Step 3 • Text Processing: Pattern Matching, Z/KMP & Tries',
  },
  {
    category: 'LINKED_LIST',
    number: 4,
    title: 'Category 4: Linked List Algorithms',
    shortTitle: 'Linked List',
    learningOrderHint: 'Step 4 • Pointer Manipulation: Reversal, Cycle Detection & Merge',
  },
  {
    category: 'STACK_QUEUE',
    number: 5,
    title: 'Category 5: Stack & Queue Algorithms',
    shortTitle: 'Stack & Queue',
    learningOrderHint: 'Step 5 • LIFO/FIFO Patterns: Monotonic Stacks, Deques & Heaps',
  },
  {
    category: 'TREE',
    number: 6,
    title: 'Category 6: Tree Algorithms',
    shortTitle: 'Trees',
    learningOrderHint: 'Step 6 • Hierarchical Data: Binary Trees, BST & Balanced/Range Trees',
  },
  {
    category: 'GRAPH',
    number: 7,
    title: 'Category 7: Graph Algorithms',
    shortTitle: 'Graphs',
    learningOrderHint: 'Step 7 • Networks: Traversals, Shortest Paths, MST, SCC & Flow',
  },
  {
    category: 'DYNAMIC_PROGRAMMING',
    number: 8,
    title: 'Category 8: Dynamic Programming Algorithms',
    shortTitle: 'Dynamic Programming',
    learningOrderHint: 'Step 8 • Optimal Substructure: 1D DP, 2D DP & State Compression',
  },
  {
    category: 'GREEDY',
    number: 9,
    title: 'Category 9: Greedy Algorithms',
    shortTitle: 'Greedy',
    learningOrderHint: 'Step 9 • Local Optima: Intervals, Scheduling & Huffman Coding',
  },
  {
    category: 'BACKTRACKING',
    number: 10,
    title: 'Category 10: Backtracking Algorithms',
    shortTitle: 'Backtracking',
    learningOrderHint: 'Step 10 • Constraint Search: Permutations, Subsets & N-Queens',
  },
  {
    category: 'BIT_MANIPULATION',
    number: 11,
    title: 'Category 11: Bit Manipulation Algorithms',
    shortTitle: 'Bit Manipulation',
    learningOrderHint: 'Step 11 • Bitwise Tricks: Masks, Parity, Kernighan & Gray Code',
  },
  {
    category: 'MATHEMATICAL',
    number: 12,
    title: 'Category 12: Mathematical Algorithms',
    shortTitle: 'Mathematical',
    learningOrderHint: 'Step 12 • Number Theory: Primes, Modular Arithmetic & Combinatorics',
  },
  {
    category: 'COMPUTATIONAL_GEOMETRY',
    number: 13,
    title: 'Category 13: Computational Geometry',
    shortTitle: 'Geometry',
    learningOrderHint: 'Step 13 • Spatial Algorithms: Convex Hull, Line Intersection & Sweep Line',
  },
  {
    category: 'CONCURRENCY_ADVANCED',
    number: 14,
    title: 'Category 14: Concurrency & Advanced (Bonus)',
    shortTitle: 'Concurrency & Bonus',
    learningOrderHint: 'Step 14 • Java Concurrency: BlockingQueue, Executors & CompletableFuture',
  },
];

export function normalizeAlgorithmCategory(category: AlgorithmCategory): AlgorithmCategory {
  if (category === 'SEARCHING') {
    return 'ARRAYS_TECHNIQUES';
  }
  if (category === 'LINEAR_DS') {
    return 'STACK_QUEUE';
  }
  return category;
}

export function getAlgorithmCategoryMeta(
  category: AlgorithmCategory,
): AlgorithmCategoryMeta | undefined {
  const normalized = normalizeAlgorithmCategory(category);
  return ALGORITHM_CATEGORIES.find((meta) => meta.category === normalized);
}
