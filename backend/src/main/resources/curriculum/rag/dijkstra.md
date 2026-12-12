# Dijkstra Shortest Path Algorithm

Dijkstra finds single-source shortest paths on graphs with non-negative edge weights (`w >= 0`). It greedily extracts the minimum-distance unsettled vertex from a `PriorityQueue` and relaxes outgoing edges `dist[u] + w < dist[v]`.

**Complexity & Pitfalls:** Runs in `O((V + E) log V)` time with binary heaps (`O(V + E)` space). Skip stale heap entries (`if (d > dist[u]) continue;`) and note negative edges invalidate greedy settlement.
