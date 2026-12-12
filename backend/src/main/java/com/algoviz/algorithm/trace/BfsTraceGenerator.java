package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class BfsTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            void bfs(Map<Integer, List<Integer>> graph, int start) {
                Set<Integer> visited = new LinkedHashSet<>();
                Queue<Integer> queue = new ArrayDeque<>();
                visited.add(start);
                queue.add(start);
                while (!queue.isEmpty()) {
                    int node = queue.poll();
                    for (int next : graph.getOrDefault(node, List.of())) {
                        if (visited.add(next)) {
                            queue.add(next);
                        }
                    }
                }
            }""";

    @Override
    public String slug() {
        return "bfs";
    }

    @Override
    public String name() {
        return "Breadth-First Search (BFS)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.GRAPH;
    }

    @Override
    public String subCategory() {
        return "7.1 Traversal";
    }

    @Override
    public int displayOrder() {
        return 1;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Explores a graph level by level using a FIFO queue.";
    }

    @Override
    public String timeComplexity() {
        return "O(V + E)";
    }

    @Override
    public String spaceComplexity() {
        return "O(V)";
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
                        List.of(List.of(0, 1), List.of(0, 2), List.of(1, 3), List.of(2, 4), List.of(3, 5))));
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        Map<Integer, List<Integer>> adj = GraphTraceSupport.extractAdjacency(request);
        int start = GraphTraceSupport.extractStartNode(request, adj);
        TraceBuilder builder = new TraceBuilder(CODE);

        Set<Integer> visited = new LinkedHashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ENQUEUE,
                5,
                GraphTraceSupport.graphSnapshot(adj, start, visited, List.copyOf(queue)),
                Map.of("start", start, "queue", List.copyOf(queue)),
                "Start BFS at node " + start);

        while (!queue.isEmpty()) {
            int node = queue.poll();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.VISIT,
                    7,
                    GraphTraceSupport.graphSnapshot(adj, node, visited, List.copyOf(queue)),
                    Map.of("node", node, "visited", List.copyOf(visited)),
                    "Visit node " + node);
            for (int next : adj.getOrDefault(node, List.of())) {
                builder.incrementComparisons();
                if (visited.add(next)) {
                    queue.add(next);
                    builder.addStep(
                            AlgorithmModuleService.TraceOperationType.ENQUEUE,
                            10,
                            GraphTraceSupport.graphSnapshot(adj, next, visited, List.copyOf(queue)),
                            Map.of("from", node, "enqueued", next, "queue", List.copyOf(queue)),
                            "Discover & enqueue neighbor " + next);
                }
            }
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                14,
                GraphTraceSupport.graphSnapshot(adj, null, visited, List.of()),
                Map.of("order", List.copyOf(visited)),
                "BFS complete: " + visited);
        return builder.build();
    }
}
