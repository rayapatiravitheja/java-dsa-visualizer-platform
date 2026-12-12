# Depth-First Search (DFS)

DFS explores as far down each neighbor branch as possible before backtracking, using either recursion (JVM call stack) or an explicit `ArrayDeque` stack together with a `visited` tracker.

**Complexity & Uses:** Runs in `O(V + E)` time and `O(V)` auxiliary space. Useful for connected components, topological ordering, cycle detection (3-color white/gray/black states), and maze/tree path exploration.
