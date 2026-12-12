# Breadth-First Search (BFS)

BFS traverses a graph level by level from a source vertex using a FIFO `Queue<Integer>` (`ArrayDeque`) and a `visited` array/set. Marking vertices as visited AT ENQUEUE TIME (rather than dequeue time) prevents duplicate queue insertions.

**Complexity & Properties:** Runs in `O(V + E)` time and `O(V)` auxiliary space on adjacency lists. Guarantees the shortest path (minimum edge count) on unweighted graphs.
