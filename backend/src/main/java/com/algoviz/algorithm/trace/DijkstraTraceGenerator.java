package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DijkstraTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            void dijkstra(Map<Integer, List<Edge>> graph, int start) {
                Map<Integer, Integer> dist = new HashMap<>();
                PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
                dist.put(start, 0);
                pq.add(new int[] { start, 0 });
                while (!pq.isEmpty()) {
                    int[] cur = pq.poll();
                    int u = cur[0], d = cur[1];
                    if (d > dist.getOrDefault(u, Integer.MAX_VALUE)) continue;
                    for (Edge e : graph.getOrDefault(u, List.of())) {
                        if (d + e.weight < dist.getOrDefault(e.to, Integer.MAX_VALUE)) {
                            dist.put(e.to, d + e.weight);
                            pq.add(new int[] { e.to, d + e.weight });
                        }
                    }
                }
            }""";

    @Override
    public String slug() {
        return "dijkstra";
    }

    @Override
    public String name() {
        return "Dijkstra's Shortest Path";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.GRAPH;
    }

    @Override
    public String subCategory() {
        return "7.2 Shortest Path";
    }

    @Override
    public int displayOrder() {
        return 4;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P2;
    }

    @Override
    public String description() {
        return "Computes single-source shortest paths over non-negative weighted edges using a min-priority queue.";
    }

    @Override
    public String timeComplexity() {
        return "O((V + E) log V)";
    }

    @Override
    public String spaceComplexity() {
        return "O(V + E)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of(
                "graphInput",
                Map.of(
                        "start",
                        0,
                        "edges",
                        List.of(
                                List.of(0, 1, 4),
                                List.of(0, 2, 1),
                                List.of(2, 1, 2),
                                List.of(1, 3, 1),
                                List.of(2, 3, 5),
                                List.of(3, 4, 3))));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        Map<Integer, List<GraphTraceSupport.WeightedEdge>> adj = GraphTraceSupport.extractWeightedAdjacency(request);
        int start = GraphTraceSupport.extractStartNode(request, adj);
        TraceBuilder builder = new TraceBuilder(CODE);

        Map<Integer, Integer> dist = new LinkedHashMap<>();
        dist.put(start, 0);
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
        pq.add(new int[] {start, 0});
        Set<Integer> visited = new LinkedHashSet<>();

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ENQUEUE,
                5,
                GraphTraceSupport.weightedGraphSnapshot(adj, start, null, visited, frontierNodes(pq), dist),
                Map.of("start", start, "distStart", 0),
                "Initialize dist[" + start + "] = 0 and enqueue into min-priority queue");

        while (!pq.isEmpty()) {
            int[] cur = pq.poll();
            int u = cur[0];
            int d = cur[1];
            int known = dist.getOrDefault(u, Integer.MAX_VALUE);
            if (d > known || !visited.add(u)) {
                continue;
            }
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.VISIT,
                    8,
                    GraphTraceSupport.weightedGraphSnapshot(adj, u, null, visited, frontierNodes(pq), dist),
                    Map.of("u", u, "distU", d),
                    "Settle vertex " + u + " with shortest distance " + d);

            for (GraphTraceSupport.WeightedEdge edge : adj.getOrDefault(u, List.of())) {
                int v = edge.to();
                int candidate = d + edge.weight();
                int currentDist = dist.getOrDefault(v, Integer.MAX_VALUE);
                builder.incrementComparisons();
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.COMPARE,
                        11,
                        GraphTraceSupport.weightedGraphSnapshot(
                                adj, v, List.of(u, v), visited, frontierNodes(pq), dist),
                        Map.of(
                                "u",
                                u,
                                "v",
                                v,
                                "candidate",
                                candidate,
                                "currentDist",
                                currentDist == Integer.MAX_VALUE ? "INF" : currentDist),
                        "Check edge " + u + " -> " + v + " (w=" + edge.weight() + "): candidate " + candidate);
                if (candidate < currentDist) {
                    dist.put(v, candidate);
                    pq.add(new int[] {v, candidate});
                    builder.incrementSwaps();
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ASSIGN,
                            12,
                            GraphTraceSupport.weightedGraphSnapshot(
                                    adj, v, List.of(u, v), visited, frontierNodes(pq), dist),
                            Map.of("u", u, "v", v, "newDist", candidate),
                            "Relax dist[" + v + "] = " + candidate + " via " + u);
                }
            }
        }

        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                17,
                GraphTraceSupport.weightedGraphSnapshot(adj, null, null, visited, List.of(), dist),
                Map.of("distances", new LinkedHashMap<>(dist)),
                "Dijkstra shortest paths complete");
        return builder.build();
    }

    private List<Integer> frontierNodes(PriorityQueue<int[]> pq) {
        List<int[]> sorted = new ArrayList<>(pq);
        sorted.sort(Comparator.comparingInt(a -> a[1]));
        List<Integer> result = new ArrayList<>(sorted.size());
        for (int[] entry : sorted) {
            result.add(entry[0]);
        }
        return result;
    }
}
