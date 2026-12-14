import { expect, test, type Page } from '@playwright/test';

type Role = 'STUDENT' | 'INSTRUCTOR' | 'ADMIN';

async function installApiMocks(page: Page, initialRole: Role = 'STUDENT') {
  let activeRole: Role = initialRole;
  let lessonCompleted = false;
  let publishedCourse = false;
  let quotaLimit = 25;

  const currentUser = () => ({
    id: activeRole === 'ADMIN' ? 'u-admin' : activeRole === 'INSTRUCTOR' ? 'u-instr' : 'u-student',
    email: `${activeRole.toLowerCase()}@algoviz.dev`,
    username: activeRole.toLowerCase(),
    displayName:
      activeRole === 'ADMIN'
        ? 'Grace Admin'
        : activeRole === 'INSTRUCTOR'
          ? 'Prof Alan'
          : 'Ada Lovelace',
    bio: 'Java 21 DSA Learner',
    role: activeRole,
    active: true,
    themePreference: 'SYSTEM',
    dailyGoalMinutes: 30,
    leaderboardOptIn: true,
    createdAt: '2026-12-08T00:00:00Z',
  });

  await page.route('**/api/v1/**', async (route) => {
    const req = route.request();
    const url = new URL(req.url());
    const pathname = url.pathname;
    const method = req.method();

    if (pathname === '/api/v1/health') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          status: 'UP',
          database: 'UP',
          redis: 'UP',
          timestamp: '2026-12-09T10:00:00Z',
        }),
      });
    }

    if (pathname === '/api/v1/public/showcase' && method === 'GET') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          totalAlgorithms: 209,
          liveTraceCount: 39,
          categoryCount: 14,
          courseCount: 3,
          lessonCount: 21,
          challengeCount: 11,
          ragDocumentCount: 212,
          featuredSlugs: ['bubble-sort', 'kmp-pattern-matching', 'zero-one-knapsack', 'n-queens'],
          algorithms: [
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
              slug: 'dijkstra',
              name: 'Dijkstra Shortest Path',
              category: 'GRAPH',
              subCategory: '7.2 Shortest Path',
              priorityTier: 'P2',
              timeComplexity: 'O((V+E) log V)',
              spaceComplexity: 'O(V+E)',
              isDsLab: false,
              traceSupported: true,
              stable: null,
              displayOrder: 1,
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
          ],
          courses: [
            {
              slug: 'java-dsa-foundations',
              title: 'Java Data Structures & Algorithms Foundations',
              description:
                'Master sorting, searching, linear structures, trees, and graphs in Java 21.',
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
        }),
      });
    }

    if (pathname === '/api/v1/public/trace-preview' && method === 'POST') {
      const body = req.postDataJSON() as {
        slug?: string;
        arrayInput?: number[];
        textInput?: string;
        patternInput?: string;
        targetValue?: number;
      };
      if (body.slug === 'kmp-pattern-matching') {
        const textVal = body.textInput ?? 'ababcabcabababd';
        const patternVal = body.patternInput ?? 'ababd';
        return route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({
            algorithmSlug: 'kmp-pattern-matching',
            referenceJavaCode:
              'public static List<Integer> kmpSearch(String text, String pattern) { return List.of(); }',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                activeLine: 1,
                operationType: 'FOUND',
                explanation: `Live preview matched "${patternVal}" in "${textVal}".`,
                variables: { matchIndex: 0 },
                metrics: { comparisons: 4, swaps: 0, steps: 1 },
                stateSnapshot: {
                  text: textVal,
                  pattern: patternVal,
                  textIndex: Math.max(0, textVal.length - 1),
                  patternIndex: Math.max(0, patternVal.length - 1),
                  patternOffset: 0,
                  matchedIndices: [0],
                  auxArray: new Array(patternVal.length).fill(0),
                  auxLabel: 'LPS',
                },
              },
            ],
          }),
        });
      }
      if (body.slug === 'n-queens') {
        return route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({
            algorithmSlug: 'n-queens',
            referenceJavaCode:
              'public static List<List<String>> solveNQueens(int n) { return List.of(); }',
            totalSteps: 1,
            steps: [
              {
                stepIndex: 0,
                activeLine: 1,
                operationType: 'DONE',
                explanation: `Live preview N-Queens complete for n=${body.targetValue ?? 4}.`,
                variables: { n: body.targetValue ?? 4, solutionsCount: 2 },
                metrics: { comparisons: 16, swaps: 0, steps: 1 },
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
              },
            ],
          }),
        });
      }
      const arr = body.arrayInput ?? [5, 1, 4, 2, 8];
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          algorithmSlug: body.slug ?? 'bubble-sort',
          referenceJavaCode: 'public static void bubbleSort(int[] arr) {}',
          totalSteps: 1,
          steps: [
            {
              stepIndex: 0,
              activeLine: 1,
              operationType: 'DONE',
              explanation: 'Live preview trace ready.',
              variables: { n: arr.length },
              metrics: { comparisons: 4, swaps: 2, steps: 1 },
              stateSnapshot: {
                array: [...arr].sort((a, b) => a - b),
                activeIndices: [],
                sortedIndices: arr.map((_, idx) => idx),
                pivotIndex: null,
              },
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/auth/login' && method === 'POST') {
      const body = req.postDataJSON() as { identifier?: string };
      if (body.identifier?.includes('admin')) {
        activeRole = 'ADMIN';
      } else if (body.identifier?.includes('instr')) {
        activeRole = 'INSTRUCTOR';
      } else {
        activeRole = 'STUDENT';
      }
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          accessToken: `jwt-${activeRole.toLowerCase()}`,
          refreshToken: `ref-${activeRole.toLowerCase()}`,
          expiresInSeconds: 900,
          user: currentUser(),
        }),
      });
    }

    if (pathname === '/api/v1/auth/refresh' && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          accessToken: `jwt-${activeRole.toLowerCase()}`,
          refreshToken: `ref-${activeRole.toLowerCase()}`,
          expiresInSeconds: 900,
          user: currentUser(),
        }),
      });
    }

    if (pathname === '/api/v1/analytics/me/summary') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          completedLessons: lessonCompleted ? 1 : 0,
          totalLessons: 3,
          solvedChallenges: 1,
          totalChallenges: 2,
          recentActivities: [
            {
              type: 'LESSON_COMPLETED',
              title: 'Bubble Sort Essentials',
              timestamp: '2026-12-09T09:00:00Z',
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/analytics/me/topics') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            topicSlug: 'sorting-and-searching',
            topicTitle: 'Sorting & Searching',
            masteryPct: 85.0,
            lessonsPct: 100.0,
            challengesPct: 100.0,
            quizBestPct: 50.0,
          },
          {
            topicSlug: 'linear-and-tree-structures',
            topicTitle: 'Linear & Tree Data Structures',
            masteryPct: 20.0,
            lessonsPct: 50.0,
            challengesPct: 0.0,
            quizBestPct: null,
          },
        ]),
      });
    }

    if (pathname === '/api/v1/analytics/me/recommendations') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            topicSlug: 'linear-and-tree-structures',
            topicTitle: 'Linear & Tree Data Structures',
            reason: 'Complete remaining lessons in Linear & Tree Data Structures',
            currentMasteryPct: 20.0,
          },
        ]),
      });
    }

    if (pathname === '/api/v1/gamification/me') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          totalXp: 195,
          currentStreakDays: 3,
          longestStreakDays: 5,
          badges: [
            {
              code: 'FIRST_LESSON',
              name: 'First Byte Mastered',
              description: 'Complete your first published Java DSA lesson.',
              awardedAt: '2026-12-09T09:00:00Z',
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/gamification/leaderboard') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 10,
          totalElements: 1,
          totalPages: 1,
          hasNext: false,
          items: [{ rank: 1, displayName: 'Ada Lovelace', totalXp: 195, currentStreakDays: 3 }],
        }),
      });
    }

    if (pathname === '/api/v1/courses') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 24,
          totalElements: 1,
          totalPages: 1,
          hasNext: false,
          items: [
            {
              id: 'c-1',
              slug: 'java-dsa-foundations',
              title: 'Java Data Structures & Algorithms Foundations',
              description:
                'Master sorting, searching, linear structures, trees, and graphs in Java 21.',
              difficulty: 'BEGINNER',
              sortOrder: 1,
              status: 'PUBLISHED',
              topicCount: 2,
              lessonCount: 3,
              completedLessonCount: lessonCompleted ? 1 : 0,
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/courses/java-dsa-foundations') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          course: {
            id: 'c-1',
            slug: 'java-dsa-foundations',
            title: 'Java Data Structures & Algorithms Foundations',
            description: 'Core Java 21 DSA track.',
            difficulty: 'BEGINNER',
            sortOrder: 1,
            status: 'PUBLISHED',
            topicCount: 2,
            lessonCount: 3,
            completedLessonCount: lessonCompleted ? 1 : 0,
          },
          topics: [
            {
              id: 't-1',
              slug: 'sorting-and-searching',
              title: 'Sorting & Searching',
              description: 'Compare quadratic and divide-and-conquer algorithms.',
              sortOrder: 1,
              lessons: [
                {
                  id: 'l-1',
                  slug: 'bubble-sort-essentials',
                  title: 'Bubble Sort Essentials',
                  sortOrder: 1,
                  linkedAlgorithmSlug: 'bubble-sort',
                  completed: lessonCompleted,
                },
              ],
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/lessons/bubble-sort-essentials') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'l-1',
          topicId: 't-1',
          slug: 'bubble-sort-essentials',
          title: 'Bubble Sort Essentials',
          contentMarkdown: '# Bubble Sort\nSwaps adjacent out-of-order pairs.',
          timeComplexity: 'O(n^2)',
          spaceComplexity: 'O(1)',
          referenceJavaCode: 'public static void bubbleSort(int[] arr) { }',
          linkedAlgorithmSlug: 'bubble-sort',
          status: 'PUBLISHED',
          completed: lessonCompleted,
        }),
      });
    }

    if (pathname === '/api/v1/lessons/l-1/complete' && method === 'POST') {
      lessonCompleted = true;
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          lessonId: 'l-1',
          completed: true,
          completedAt: '2026-12-09T10:05:00Z',
        }),
      });
    }

    if (pathname === '/api/v1/algorithms') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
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
            slug: 'dijkstra',
            name: 'Dijkstra Shortest Path',
            category: 'GRAPH',
            subCategory: '7.2 Shortest Path',
            priorityTier: 'P2',
            timeComplexity: 'O((V+E) log V)',
            spaceComplexity: 'O(V+E)',
            isDsLab: false,
            traceSupported: true,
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
      });
    }

    if (pathname === '/api/v1/algorithms/bubble-sort') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          slug: 'bubble-sort',
          name: 'Bubble Sort',
          category: 'SORTING',
          subCategory: null,
          priorityTier: 'P0',
          description: 'Repeated adjacent comparison sort.',
          timeComplexity: 'O(n^2)',
          spaceComplexity: 'O(1)',
          referenceJavaCode: 'void bubbleSort(int[] arr) {\n  // swap if arr[j] > arr[j+1]\n}',
          defaultInput: { arrayInput: [5, 1, 4, 2] },
          maxInputSize: 30,
          isDsLab: false,
          traceSupported: true,
          stable: true,
          javaNote: null,
          displayOrder: 1,
        }),
      });
    }

    if (pathname === '/api/v1/algorithms/tim-sort') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          slug: 'tim-sort',
          name: 'Tim Sort (Java Arrays.sort for objects)',
          category: 'SORTING',
          subCategory: null,
          priorityTier: 'P1',
          description: 'Hybrid Merge + Insertion sort used by Arrays.sort(Object[]).',
          timeComplexity: 'Best O(n) | Avg O(n log n) | Worst O(n log n)',
          spaceComplexity: 'O(n)',
          referenceJavaCode:
            'public class Main {\n  public static void main(String[] args) {\n    System.out.println("TimSort Reference");\n  }\n}',
          defaultInput: {},
          maxInputSize: 30,
          isDsLab: false,
          traceSupported: false,
          stable: true,
          javaNote:
            'Arrays.sort(int[]) -> Dual-Pivot QuickSort (primitives). Arrays.sort(Object[]) -> TimSort (stable).',
          displayOrder: 11,
        }),
      });
    }

    if (pathname === '/api/v1/algorithms/bubble-sort/trace' && method === 'POST') {
      const body = req.postDataJSON() as { arrayInput?: number[]; array?: number[] };
      const arr = body.arrayInput ?? body.array;
      if (!arr || arr.length === 0 || arr.length > 30) {
        return route.fulfill({
          status: 400,
          contentType: 'application/json',
          body: JSON.stringify({
            code: 'INVALID_TRACE_INPUT',
            message: 'Array size must be between 1 and 30 elements.',
            timestamp: '2026-12-09T10:00:00Z',
            correlationId: 'cid-trace-400',
            path: pathname,
            fieldErrors: [],
          }),
        });
      }
      const sorted = [...arr].sort((a, b) => a - b);
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          algorithmSlug: 'bubble-sort',
          referenceJavaCode: 'void bubbleSort(int[] arr) {\n  // swap\n}',
          totalSteps: 2,
          steps: [
            {
              stepIndex: 0,
              activeLine: 1,
              operationType: 'COMPARE',
              explanation: 'Comparing first pair',
              variables: { i: 0, j: 1 },
              metrics: { comparisons: 1, swaps: 0, steps: 1 },
              stateSnapshot: {
                array: arr,
                activeIndices: [0, 1],
                sortedIndices: [],
                comparisons: 1,
                swaps: 0,
              },
            },
            {
              stepIndex: 1,
              activeLine: 2,
              operationType: 'DONE',
              explanation: 'Array sorted.',
              variables: {},
              metrics: { comparisons: 4, swaps: 2, steps: 2 },
              stateSnapshot: {
                array: sorted,
                activeIndices: [],
                sortedIndices: sorted.map((_, idx) => idx),
                comparisons: 4,
                swaps: 2,
              },
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/algorithms/dijkstra') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          slug: 'dijkstra',
          name: 'Dijkstra Shortest Path',
          category: 'GRAPH',
          subCategory: '7.2 Shortest Path',
          priorityTier: 'P2',
          description: 'Non-negative weighted shortest path.',
          timeComplexity: 'O((V+E) log V)',
          spaceComplexity: 'O(V+E)',
          referenceJavaCode: 'void dijkstra(int start) {\n  // relax edges\n}',
          defaultInput: {
            graphInput: {
              start: 0,
              edges: [
                [0, 1, 4],
                [0, 2, 1],
                [2, 1, 2],
                [1, 3, 1],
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
      });
    }

    if (pathname === '/api/v1/algorithms/dijkstra/trace' && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          algorithmSlug: 'dijkstra',
          referenceJavaCode: 'void dijkstra(int start) {\n  // relax edges\n}',
          totalSteps: 1,
          steps: [
            {
              stepIndex: 0,
              activeLine: 1,
              operationType: 'DONE',
              explanation: 'Settled shortest paths.',
              variables: { start: 0 },
              metrics: { comparisons: 4, swaps: 0, steps: 1 },
              stateSnapshot: {
                nodes: [0, 1, 2, 3],
                edges: [
                  { from: 0, to: 1, weight: 4 },
                  { from: 0, to: 2, weight: 1 },
                  { from: 2, to: 1, weight: 2 },
                  { from: 1, to: 3, weight: 1 },
                ],
                visited: [0, 2, 1, 3],
                frontier: [],
                distances: { '0': 0, '1': 3, '2': 1, '3': 4 },
                order: [0, 2, 1, 3],
              },
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/algorithms/kmp-pattern-matching') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          slug: 'kmp-pattern-matching',
          name: 'KMP (Knuth-Morris-Pratt)',
          category: 'STRINGS',
          subCategory: null,
          priorityTier: 'P0',
          description: 'Prefix-suffix linear-time string search.',
          timeComplexity: 'O(n + m)',
          spaceComplexity: 'O(m)',
          referenceJavaCode: 'void kmpSearch(String text, String pattern) {}',
          defaultInput: { textInput: 'ababcababd', patternInput: 'ababd' },
          maxInputSize: 64,
          isDsLab: false,
          traceSupported: true,
          stable: null,
          javaNote: null,
          displayOrder: 2,
        }),
      });
    }

    if (pathname === '/api/v1/algorithms/kmp-pattern-matching/trace' && method === 'POST') {
      const body = req.postDataJSON() as { textInput?: string; patternInput?: string };
      const textVal = body.textInput ?? 'ababcababd';
      const patternVal = body.patternInput ?? 'ababd';
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          algorithmSlug: 'kmp-pattern-matching',
          referenceJavaCode: 'void kmpSearch(String text, String pattern) {}',
          totalSteps: 1,
          steps: [
            {
              stepIndex: 0,
              activeLine: 1,
              operationType: 'FOUND',
              explanation: `KMP matched "${patternVal}" in "${textVal}".`,
              variables: { matchIndex: 5 },
              metrics: { comparisons: 10, swaps: 0, steps: 1 },
              stateSnapshot: {
                text: textVal,
                pattern: patternVal,
                textIndex: Math.max(0, textVal.length - 1),
                patternIndex: Math.max(0, patternVal.length - 1),
                patternOffset: Math.max(0, textVal.length - patternVal.length),
                matchedIndices: [Math.max(0, textVal.length - patternVal.length)],
                auxArray: new Array(patternVal.length).fill(0),
                auxLabel: 'LPS',
              },
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/algorithms/n-queens') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          slug: 'n-queens',
          name: 'N-Queens',
          category: 'BACKTRACKING',
          subCategory: null,
          priorityTier: 'P0',
          description: 'Places N queens on an N x N chessboard.',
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
      });
    }

    if (pathname === '/api/v1/algorithms/n-queens/trace' && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          algorithmSlug: 'n-queens',
          referenceJavaCode: 'void solveNQueens(int n) {}',
          totalSteps: 1,
          steps: [
            {
              stepIndex: 0,
              activeLine: 1,
              operationType: 'DONE',
              explanation: 'N-Queens complete for n=4: found 2 solution(s)',
              variables: { n: 4, solutionsCount: 2 },
              metrics: { comparisons: 20, swaps: 4, steps: 1 },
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
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/drafts') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          contextType: url.searchParams.get('contextType') ?? 'SANDBOX',
          challengeId: null,
          sourceCode:
            'public class Main { public static void main(String[] a) { System.out.println(42); } }',
          stdinPayload: '',
          updatedAt: null,
        }),
      });
    }

    if (pathname === '/api/v1/executions' && method === 'POST') {
      return route.fulfill({
        status: 202,
        contentType: 'application/json',
        body: JSON.stringify({
          jobId: 'job-e2e-1',
          status: 'QUEUED',
          sseUrl: '/api/v1/executions/job-e2e-1/events',
          pollUrl: '/api/v1/executions/job-e2e-1',
        }),
      });
    }

    if (
      pathname === '/api/v1/executions/job-e2e-1/events' ||
      pathname === '/api/v1/executions/job-e2e-2/events'
    ) {
      return route.fulfill({ status: 503, body: 'SSE disabled in test' });
    }

    if (pathname === '/api/v1/executions/job-e2e-1') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          jobId: 'job-e2e-1',
          jobType: 'FREEFORM',
          status: 'COMPLETED',
          stdout: '42\n',
          stderr: null,
          compileError: null,
          exitCode: 0,
          executionTimeMs: 95,
          verdictSummary: null,
          createdAt: '2026-12-09T10:00:00Z',
          completedAt: '2026-12-09T10:00:01Z',
        }),
      });
    }

    if (pathname === '/api/v1/ai/tutor/quota') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          dailyLimit: quotaLimit,
          usedToday: 3,
          remainingToday: Math.max(0, quotaLimit - 3),
          aiEnabled: true,
          resetsAt: '2026-12-10T00:00:00Z',
        }),
      });
    }

    if (pathname === '/api/v1/ai/tutor/ask' && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          answerMarkdown: 'Practice question: trace `[5, 1, 4, 2]` pass by pass.',
          providerUsed: 'FALLBACK',
          fallbackUsed: true,
          referencedSources: ['Bubble Sort Essentials'],
          remainingUserDailyQuota: Math.max(0, quotaLimit - 3),
        }),
      });
    }

    if (pathname === '/api/v1/challenges/two-sum-java') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'ch-1',
          slug: 'two-sum-java',
          title: 'Two Sum',
          descriptionMarkdown: 'Return indices of the two numbers summing to `target`.',
          difficulty: 'EASY',
          starterCode:
            'public class Solution { public int[] twoSum(int[] nums, int target) { return new int[]{}; } }',
          methodSignature: 'int[] twoSum(int[] nums, int target)',
          timeLimitMs: 3000,
          memoryLimitMb: 256,
          publicTestCases: [
            {
              ordinal: 1,
              inputPayload: '2,7,11,15|9',
              expectedOutput: '[0,1]',
              explanation: '2+7=9',
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/challenges/two-sum-java/submissions') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 10,
          totalElements: 0,
          totalPages: 0,
          hasNext: false,
          items: [],
        }),
      });
    }

    if (pathname === '/api/v1/challenges/two-sum-java/submit' && method === 'POST') {
      return route.fulfill({
        status: 202,
        contentType: 'application/json',
        body: JSON.stringify({ submissionId: 'sub-e2e', jobId: 'job-e2e-2', verdict: 'PENDING' }),
      });
    }

    if (pathname === '/api/v1/executions/job-e2e-2') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          jobId: 'job-e2e-2',
          jobType: 'CHALLENGE',
          status: 'COMPLETED',
          stdout: null,
          stderr: null,
          compileError: null,
          exitCode: 0,
          executionTimeMs: 52,
          verdictSummary: { verdict: 'ACCEPTED', passedTests: 3, totalTests: 3 },
          createdAt: '2026-12-09T10:01:00Z',
          completedAt: '2026-12-09T10:01:01Z',
        }),
      });
    }

    if (pathname === '/api/v1/assessments/sorting-and-searching' && method === 'GET') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'q-1',
          slug: 'sorting-searching-fundamentals',
          title: 'Sorting & Searching Fundamentals',
          description: 'Core complexity assessment',
          passingScorePct: 70,
          questions: [
            {
              id: 'qq-1',
              ordinal: 1,
              questionMarkdown: 'Best-case time of optimized Bubble Sort?',
              options: [
                { id: 'a', text: 'O(n)' },
                { id: 'b', text: 'O(n^2)' },
              ],
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/assessments/sorting-and-searching/attempts') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 10,
          totalElements: 0,
          totalPages: 0,
          hasNext: false,
          items: [],
        }),
      });
    }

    if (pathname === '/api/v1/assessments/sorting-and-searching/submit' && method === 'POST') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          attemptId: 'att-e2e',
          scorePct: 100,
          correctCount: 1,
          totalQuestions: 1,
          passed: true,
          submittedAt: '2026-12-09T10:02:00Z',
          feedback: [
            {
              questionId: 'qq-1',
              selectedOptionId: 'a',
              correctOptionId: 'a',
              isCorrect: true,
              explanationMarkdown: 'Early exit flag halts after the first sorted scan.',
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/instructor/courses' && method === 'GET') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
          hasNext: false,
          items: [
            {
              id: 'c-1',
              slug: 'java-dsa-foundations',
              title: 'Java DSA Foundations',
              description: 'Core DSA',
              difficulty: 'BEGINNER',
              sortOrder: 1,
              status: publishedCourse ? 'PUBLISHED' : 'DRAFT',
              topicCount: 2,
              lessonCount: 3,
              completedLessonCount: 0,
            },
          ],
        }),
      });
    }

    if (pathname === '/api/v1/instructor/courses/c-1/publish' && method === 'PATCH') {
      publishedCourse = true;
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'c-1',
          slug: 'java-dsa-foundations',
          title: 'Java DSA Foundations',
          description: 'Core DSA',
          difficulty: 'BEGINNER',
          sortOrder: 1,
          status: 'PUBLISHED',
          topicCount: 2,
          lessonCount: 3,
          completedLessonCount: 0,
        }),
      });
    }

    if (pathname === '/api/v1/instructor/analytics/cohort') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          totalStudents: 24,
          averageLessonCompletionPct: 68.5,
          challengeAcceptanceRatePct: 62.0,
          averageQuizScorePct: 84.0,
        }),
      });
    }

    if (pathname === '/api/v1/admin/users') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
          hasNext: false,
          items: [currentUser()],
        }),
      });
    }

    if (pathname === '/api/v1/admin/telemetry') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          apiStatus: 'UP',
          postgresStatus: 'UP',
          redisStatus: 'UP',
          sandboxQueueDepth: 0,
          aiCallsToday: 12,
          aiFallbackCountToday: 2,
        }),
      });
    }

    if (pathname === '/api/v1/admin/quotas' && method === 'GET') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          dailyUserLimit: quotaLimit,
          dailyGlobalLimit: 500,
          maxPromptChars: 4000,
          cacheTtlSeconds: 86400,
          aiEnabled: true,
        }),
      });
    }

    if (pathname === '/api/v1/admin/quotas' && method === 'PUT') {
      const body = req.postDataJSON() as { dailyUserLimit: number };
      quotaLimit = body.dailyUserLimit;
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ ...body }),
      });
    }

    if (pathname === '/api/v1/admin/audit-logs') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          page: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
          hasNext: false,
          items: [
            {
              id: 'aud-1',
              actorUserId: 'u-admin',
              action: 'UPDATE_AI_QUOTA',
              targetType: 'AI_QUOTA_CONFIG',
              targetId: 'DEFAULT',
              detailsJson: { dailyUserLimit: quotaLimit },
              createdAt: '2026-12-09T10:10:00Z',
            },
          ],
        }),
      });
    }

    return route.fulfill({ status: 404, contentType: 'application/json', body: '{}' });
  });
}

test('Student workflow: theme, lesson completion, Visualizer custom input + BR-002 + Dijkstra, Sandbox & P2 AI Tutor', async ({
  page,
}) => {
  await installApiMocks(page, 'STUDENT');

  await page.goto('/');
  await expect(page.getByText('API: UP')).toBeVisible();
  await page.getByRole('button', { name: /Toggle color theme/i }).click();
  await expect(page.locator('html')).toHaveClass(/dark/);

  // Interactive multi-paradigm playground & 14-category explorer on /
  const playground = page.getByTestId('public-trace-playground');
  await expect(playground.getByTestId('array-bar-renderer')).toBeVisible();
  await playground.getByRole('tab', { name: /KMP String/i }).click();
  await expect(playground.getByTestId('string-pattern-renderer')).toBeVisible();
  await playground.getByLabel(/^Text$/i).fill('ababc');
  await playground.getByLabel(/^Pattern$/i).fill('abc');
  await playground.getByRole('button', { name: /Run Live Trace/i }).click();
  await expect(playground.getByText('Live preview matched "abc" in "ababc".')).toBeVisible();

  await playground.getByRole('tab', { name: /N-Queens/i }).click();
  await expect(playground.getByTestId('backtracking-renderer')).toBeVisible();

  const directory = page.getByLabel('Interactive algorithm directory explorer');
  await directory.getByRole('tab', { name: /Sorting \(/i }).click();
  await expect(directory.getByText('Bubble Sort')).toBeVisible();
  await expect(directory.getByText('Tim Sort (Java Arrays.sort for objects)')).toBeVisible();
  await directory.getByRole('button', { name: 'Live Trace Only' }).click();
  await expect(directory.getByText('Bubble Sort')).toBeVisible();
  await expect(directory.getByText('Tim Sort (Java Arrays.sort for objects)')).not.toBeVisible();
  await directory.getByRole('button', { name: 'Reference Only' }).click();
  await expect(directory.getByText('Tim Sort (Java Arrays.sort for objects)')).toBeVisible();
  await expect(directory.getByText('Bubble Sort')).not.toBeVisible();
  await directory.getByRole('button', { name: 'All', exact: true }).click();
  await directory.getByRole('tab', { name: /^All \(/i }).click();
  await directory.getByLabel('Search platform algorithms').fill('dijkstra');
  await expect(directory.getByText('Dijkstra Shortest Path')).toBeVisible();

  // Navigate to /about from / via Architecture link and inspect interactive modules
  await page.getByRole('link', { name: 'Architecture', exact: true }).click();
  await expect(page).toHaveURL(/\/about$/);
  await expect(page.getByRole('heading', { name: 'AlgoViz Java Architecture' })).toBeVisible();

  const pipeline = page.getByLabel('Interactive architecture pipeline explorer');
  const stage3 = pipeline.getByRole('button', { name: /Hardened Docker Java 21 Sandbox/i });
  await stage3.click();
  await expect(stage3).toHaveAttribute('aria-pressed', 'true');
  await expect(
    pipeline.getByTestId('architecture-stage-inspector').getByText('3000 ms / 256 MB'),
  ).toBeVisible();

  const stage4 = pipeline.getByRole('button', { name: /Gemini \+ 212-Doc RAG & Redis Cache/i });
  await stage4.click();
  await expect(stage4).toHaveAttribute('aria-pressed', 'true');
  await expect(
    pipeline
      .getByTestId('architecture-stage-inspector')
      .getByText('FallbackAiTutorProvider', { exact: true }),
  ).toBeVisible();

  const simulator = page.getByLabel('Sandbox threat defense simulator');
  const exfilBtn = simulator.getByRole('button', { name: /Outbound Socket Exfiltration/i });
  await exfilBtn.click();
  await expect(exfilBtn).toHaveAttribute('aria-pressed', 'true');
  const threatInspector = simulator.getByTestId('sandbox-threat-inspector');
  await expect(threatInspector.getByText('--network=none', { exact: true })).toBeVisible();
  await expect(
    threatInspector.getByText('seccomp-jvm21.json (EPERM)', { exact: true }),
  ).toBeVisible();
  await expect(threatInspector.getByText('RUNTIME_ERROR', { exact: true })).toBeVisible();

  const loopBtn = simulator.getByRole('button', { name: /Infinite Loop O\(∞\)/i });
  await loopBtn.click();
  await expect(loopBtn).toHaveAttribute('aria-pressed', 'true');
  await expect(
    threatInspector.getByText('SANDBOX_RUN_TIMEOUT_MS=3000', { exact: true }),
  ).toBeVisible();
  await expect(threatInspector.getByText('TIMEOUT', { exact: true })).toBeVisible();

  await expect(page.getByText('Java Data Structures & Algorithms Foundations')).toBeVisible();
  await expect(page.getByText('Java Core Structures & Graph Algorithms')).toBeVisible();
  await expect(page.getByText('Java Algorithmic Paradigms & Advanced Topics')).toBeVisible();

  await page.goto('/login');
  await page.getByLabel(/Email or Username/i).fill('ada');
  await page.getByLabel(/Password/i).fill('StrongPass123!');
  await page.getByRole('button', { name: /Sign In/i }).click();

  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByText(/Welcome back, Ada Lovelace/i)).toBeVisible();

  await page.goto('/lessons/bubble-sort-essentials');
  await expect(page.getByRole('heading', { name: /Bubble Sort Essentials/i })).toBeVisible();
  await page.getByRole('button', { name: /Mark Lesson Complete/i }).click();
  await expect(page.getByText('Lesson Completed')).toBeVisible();

  await page.getByRole('link', { name: /Open in Visualizer/i }).click();
  await expect(page).toHaveURL(/\/visualizer\/bubble-sort/);
  await page.getByLabel('Custom Array Input').fill('5,1,4,2');
  await page.getByRole('button', { name: 'Apply Input' }).click();
  await page.getByRole('button', { name: 'Last step' }).click();
  await expect(page.getByText('Array sorted.')).toBeVisible();

  await page.getByLabel('Custom Array Input').fill('99');
  await page.getByLabel('Custom Array Input').fill('');
  await page.getByRole('button', { name: 'Apply Input' }).click();
  await expect(page.getByRole('alert')).toBeVisible();

  await page.getByLabel('Algorithm / Structure').selectOption('dijkstra');
  await expect(page).toHaveURL(/\/visualizer\/dijkstra/);
  await expect(page.getByRole('heading', { name: /Dijkstra Shortest Path/i })).toBeVisible();
  await expect(page.getByTestId('graph-svg')).toBeVisible();

  await page.getByLabel('Algorithm / Structure').selectOption('kmp-pattern-matching');
  await expect(page).toHaveURL(/\/visualizer\/kmp-pattern-matching/);
  await expect(page.getByTestId('string-pattern-renderer')).toBeVisible();
  await page.getByLabel(/^Text$/i).fill('hellohello');
  await page.getByLabel(/^Pattern$/i).fill('llo');
  await page.getByRole('button', { name: 'Apply Input' }).click();
  await expect(page.getByText('KMP matched "llo" in "hellohello".')).toBeVisible();

  await page.getByLabel('Algorithm / Structure').selectOption('n-queens');
  await expect(page).toHaveURL(/\/visualizer\/n-queens/);
  await expect(page.getByTestId('backtracking-renderer')).toBeVisible();
  await expect(page.getByText('Solutions: 2')).toBeVisible();

  await page.getByRole('button', { name: /Browse Categories \(14\)/i }).click();
  await expect(page.getByText('Category 1: Arrays & Basic Techniques')).toBeVisible();
  await expect(page.getByText('Category 2: Sorting Algorithms')).toBeVisible();
  await page.getByRole('button', { name: /Tim Sort \(Java Arrays\.sort for objects\)/i }).click();
  await expect(page).toHaveURL(/\/visualizer\/tim-sort/);
  await expect(page.getByTestId('reference-only-view')).toBeVisible();
  await expect(page.getByText(/Arrays\.sort\(Object\[\]\) -> TimSort \(stable\)/i)).toBeVisible();
  await page.getByRole('button', { name: /Try in Java Sandbox/i }).click();
  await expect(page).toHaveURL(/\/sandbox$/);
  await expect(page.getByLabel(/Java 21 Source Code/i)).toHaveValue(/TimSort Reference/);

  await page.goto('/sandbox');
  await page.getByRole('button', { name: /Run Java/i }).click();
  await expect(page.getByText('COMPLETED')).toBeVisible();
  await expect(page.locator('pre').filter({ hasText: /^42\s*$/ })).toBeVisible();

  await page.getByRole('button', { name: /AI Tutor/i }).click();
  await page.getByRole('button', { name: /Practice Q \(P2\)/i }).click();
  await page.getByRole('button', { name: /Use Suggested Prompt/i }).click();
  await page.getByRole('button', { name: /Ask AI Tutor/i }).click();
  await expect(page.getByText('Fallback Mode')).toBeVisible();
});

test('Practice challenge hidden-test isolation, MCQ assessment, Analytics badges, RBAC, Admin & mobile viewport', async ({
  page,
}) => {
  await installApiMocks(page, 'STUDENT');
  await page.goto('/login');
  await page.getByLabel(/Email or Username/i).fill('ada');
  await page.getByLabel(/Password/i).fill('StrongPass123!');
  await page.getByRole('button', { name: /Sign In/i }).click();
  await expect(page).toHaveURL(/\/dashboard$/);

  await page.goto('/challenges/two-sum-java');
  await expect(page.getByText('2,7,11,15|9')).toBeVisible();
  await expect(page.locator('body')).not.toContainText('3,3|6');
  await page.getByRole('button', { name: /Submit Solution/i }).click();
  await expect(page.getByText(/3 \/ 3 tests passed/i)).toBeVisible();

  await page.goto('/assessments/sorting-and-searching');
  await page.getByLabel('O(n)').click();
  await page.getByRole('button', { name: /Submit Assessment/i }).click();
  await expect(page.getByText(/Score: 100%/i)).toBeVisible();

  await page.goto('/analytics');
  await expect(page.getByText('First Byte Mastered')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Privacy Settings' })).toHaveAttribute(
    'href',
    '/settings/profile',
  );

  // Student blocked from Admin & Instructor routes by RBAC RoleGuard
  await page.goto('/admin');
  await expect(page.getByRole('heading', { name: 'Insufficient Permissions' })).toBeVisible();
  await page.goto('/instructor');
  await expect(page.getByRole('heading', { name: 'Insufficient Permissions' })).toBeVisible();

  // Admin Console workflow
  await page.goto('/login');
  await page.getByLabel(/Email or Username/i).fill('admin_root');
  await page.getByLabel(/Password/i).fill('AdminPass123!');
  await page.getByRole('button', { name: /Sign In/i }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await page.goto('/admin');
  await page.getByRole('button', { name: 'System & Quotas' }).click();
  await page.getByLabel('Daily User Limit').fill('40');
  await page.getByRole('button', { name: /Save Quota Configuration/i }).click();
  await expect(page.getByText('Quota settings saved.')).toBeVisible();
  await page.getByRole('button', { name: 'Audit Logs' }).click();
  await expect(page.getByText('AI_QUOTA_CONFIG:DEFAULT')).toBeVisible();

  // Instructor Studio workflow
  await page.goto('/login');
  await page.getByLabel(/Email or Username/i).fill('instr_prof');
  await page.getByLabel(/Password/i).fill('InstrPass123!');
  await page.getByRole('button', { name: /Sign In/i }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await page.goto('/instructor');
  await page.getByRole('button', { name: 'Publish' }).click();
  await expect(page.getByText('PUBLISHED', { exact: true })).toBeVisible();

  // Mobile responsive check (390px)
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/dashboard');
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth > document.documentElement.clientWidth,
  );
  expect(overflow).toBeFalsy();
});
