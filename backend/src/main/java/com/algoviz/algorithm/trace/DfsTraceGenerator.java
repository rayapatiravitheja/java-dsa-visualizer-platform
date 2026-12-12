package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DfsTraceGenerator implements TraceGenerator {

    private static final String CODE = """
            void dfs(Map<Integer, List<Integer>> graph, int node, Set<Integer> visited) {
                visited.add(node);
                for (int next : graph.getOrDefault(node, List.of())) {
                    if (!visited.contains(next)) {
                        dfs(graph, next, visited);
                    }
                }
            }""";

    @Override
    public String slug() {
        return "dfs";
    }

    @Override
    public String name() {
        return "Depth-First Search (DFS)";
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
        return 2;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Explores each branch as deeply as possible before backtracking.";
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
        dfs(adj, start, visited, builder);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                8,
                GraphTraceSupport.graphSnapshot(adj, null, visited, List.of()),
                Map.of("order", List.copyOf(visited)),
                "DFS complete: " + visited);
        return builder.build();
    }

    private void dfs(
            Map<Integer, List<Integer>> adj, int node, Set<Integer> visited, TraceBuilder builder) {
        visited.add(node);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.VISIT,
                2,
                GraphTraceSupport.graphSnapshot(adj, node, visited, List.of()),
                Map.of("node", node, "visited", List.copyOf(visited)),
                "Visit node " + node);
        for (int next : adj.getOrDefault(node, List.of())) {
            builder.incrementComparisons();
            if (!visited.contains(next)) {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                        5,
                        GraphTraceSupport.graphSnapshot(adj, next, visited, List.of()),
                        Map.of("from", node, "to", next),
                        "Traverse edge " + node + " -> " + next);
                dfs(adj, next, visited, builder);
            }
        }
    }
}
