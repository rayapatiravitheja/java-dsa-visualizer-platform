package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class GraphTraceSupport {

    public record WeightedEdge(int to, int weight) {}

    private GraphTraceSupport() {}

    public static Map<Integer, List<Integer>> extractAdjacency(AlgorithmModuleService.TraceRequest request) {
        Map<Integer, List<WeightedEdge>> weighted = extractWeightedInternal(request, false);
        Map<Integer, List<Integer>> adj = new TreeMap<>();
        for (var entry : weighted.entrySet()) {
            List<Integer> neighbors = new ArrayList<>(entry.getValue().size());
            for (WeightedEdge edge : entry.getValue()) {
                neighbors.add(edge.to());
            }
            adj.put(entry.getKey(), neighbors);
        }
        return adj;
    }

    public static Map<Integer, List<WeightedEdge>> extractWeightedAdjacency(
            AlgorithmModuleService.TraceRequest request) {
        return extractWeightedInternal(request, true);
    }

    private static Map<Integer, List<WeightedEdge>> extractWeightedInternal(
            AlgorithmModuleService.TraceRequest request, boolean weightedDefault) {
        Map<String, Object> graphInput = request != null ? request.graphInput() : null;
        if (graphInput == null || !graphInput.containsKey("edges")) {
            return weightedDefault ? defaultWeightedGraph() : defaultUnweightedGraph();
        }
        Object rawEdges = graphInput.get("edges");
        if (!(rawEdges instanceof List<?> edgeList) || edgeList.isEmpty()) {
            throw ApiException.badRequest("INVALID_GRAPH_INPUT", "Graph edges must be a non-empty list");
        }
        if (edgeList.size() > 60) {
            throw ApiException.badRequest("GRAPH_TOO_LARGE", "Graph cannot exceed 60 edges");
        }
        Map<Integer, List<WeightedEdge>> adj = new TreeMap<>();
        for (Object item : edgeList) {
            if (!(item instanceof List<?> tuple) || tuple.size() < 2) {
                throw ApiException.badRequest("INVALID_GRAPH_INPUT", "Each edge must contain [from, to]");
            }
            if (!(tuple.get(0) instanceof Number n0) || !(tuple.get(1) instanceof Number n1)) {
                throw ApiException.badRequest("INVALID_GRAPH_INPUT", "Graph vertices must be integers");
            }
            int u = n0.intValue();
            int v = n1.intValue();
            int weight = 1;
            if (tuple.size() >= 3 && tuple.get(2) instanceof Number nw) {
                weight = nw.intValue();
                if (weight < 0) {
                    throw ApiException.badRequest(
                            "INVALID_GRAPH_WEIGHT", "Edge weights must be non-negative integers");
                }
            }
            adj.computeIfAbsent(u, k -> new ArrayList<>()).add(new WeightedEdge(v, weight));
            adj.computeIfAbsent(v, k -> new ArrayList<>()).add(new WeightedEdge(u, weight));
        }
        if (adj.size() > 20) {
            throw ApiException.badRequest("GRAPH_TOO_LARGE", "Graph cannot exceed 20 vertices");
        }
        return adj;
    }

    public static int extractStartNode(
            AlgorithmModuleService.TraceRequest request, Map<Integer, ?> adj) {
        if (request != null && request.graphInput() != null && request.graphInput().get("start") instanceof Number num) {
            int start = num.intValue();
            if (!adj.containsKey(start)) {
                throw ApiException.badRequest("INVALID_GRAPH_START", "Start node " + start + " not in graph");
            }
            return start;
        }
        return adj.keySet().iterator().next();
    }

    public static Map<String, Object> graphSnapshot(
            Map<Integer, List<Integer>> adj, Integer activeNode, Set<Integer> visited, List<Integer> frontier) {
        List<Map<String, Integer>> edges = new ArrayList<>();
        for (var entry : adj.entrySet()) {
            for (Integer target : entry.getValue()) {
                if (entry.getKey() <= target) {
                    edges.add(Map.of("from", entry.getKey(), "to", target));
                }
            }
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("nodes", List.copyOf(adj.keySet()));
        snapshot.put("edges", edges);
        snapshot.put("visited", List.copyOf(visited));
        snapshot.put("frontier", frontier);
        if (activeNode != null) {
            snapshot.put("activeNode", activeNode);
        }
        return snapshot;
    }

    public static Map<String, Object> weightedGraphSnapshot(
            Map<Integer, List<WeightedEdge>> adj,
            Integer activeNode,
            List<Integer> activeEdge,
            Set<Integer> visited,
            List<Integer> frontier,
            Map<Integer, Integer> distances) {
        List<Map<String, Integer>> edges = new ArrayList<>();
        for (var entry : adj.entrySet()) {
            for (WeightedEdge edge : entry.getValue()) {
                if (entry.getKey() <= edge.to()) {
                    edges.add(Map.of("from", entry.getKey(), "to", edge.to(), "weight", edge.weight()));
                }
            }
        }
        Map<Integer, Integer> cleanDistances = new LinkedHashMap<>();
        for (Integer vertex : adj.keySet()) {
            Integer dist = distances.get(vertex);
            if (dist != null) {
                cleanDistances.put(vertex, dist);
            }
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("nodes", List.copyOf(adj.keySet()));
        snapshot.put("edges", edges);
        snapshot.put("visited", List.copyOf(visited));
        snapshot.put("frontier", frontier);
        snapshot.put("distances", cleanDistances);
        if (activeNode != null) {
            snapshot.put("activeNode", activeNode);
        }
        if (activeEdge != null && activeEdge.size() == 2) {
            snapshot.put("activeEdge", List.copyOf(activeEdge));
        }
        return snapshot;
    }

    private static Map<Integer, List<WeightedEdge>> defaultUnweightedGraph() {
        Map<Integer, List<WeightedEdge>> adj = new TreeMap<>();
        adj.put(0, new ArrayList<>(List.of(new WeightedEdge(1, 1), new WeightedEdge(2, 1))));
        adj.put(1, new ArrayList<>(List.of(new WeightedEdge(0, 1), new WeightedEdge(3, 1))));
        adj.put(2, new ArrayList<>(List.of(new WeightedEdge(0, 1), new WeightedEdge(4, 1))));
        adj.put(3, new ArrayList<>(List.of(new WeightedEdge(1, 1), new WeightedEdge(5, 1))));
        adj.put(4, new ArrayList<>(List.of(new WeightedEdge(2, 1))));
        adj.put(5, new ArrayList<>(List.of(new WeightedEdge(3, 1))));
        return adj;
    }

    private static Map<Integer, List<WeightedEdge>> defaultWeightedGraph() {
        Map<Integer, List<WeightedEdge>> adj = new TreeMap<>();
        addUndirectedWeighted(adj, 0, 1, 4);
        addUndirectedWeighted(adj, 0, 2, 1);
        addUndirectedWeighted(adj, 2, 1, 2);
        addUndirectedWeighted(adj, 1, 3, 1);
        addUndirectedWeighted(adj, 2, 3, 5);
        addUndirectedWeighted(adj, 3, 4, 3);
        return adj;
    }

    private static void addUndirectedWeighted(Map<Integer, List<WeightedEdge>> adj, int u, int v, int w) {
        adj.computeIfAbsent(u, k -> new ArrayList<>()).add(new WeightedEdge(v, w));
        adj.computeIfAbsent(v, k -> new ArrayList<>()).add(new WeightedEdge(u, w));
    }
}
