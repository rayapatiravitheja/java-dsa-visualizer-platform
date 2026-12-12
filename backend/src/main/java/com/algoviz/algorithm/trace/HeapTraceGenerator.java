package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class HeapTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            void insertMinHeap(List<Integer> heap, int val) {
                heap.add(val);
                int idx = heap.size() - 1;
                while (idx > 0) {
                    int parent = (idx - 1) / 2;
                    if (heap.get(parent) <= heap.get(idx)) break;
                    swap(heap, parent, idx);
                    idx = parent;
                }
            }
            int extractMin(List<Integer> heap) {
                int min = heap.get(0), last = heap.remove(heap.size() - 1);
                if (!heap.isEmpty()) {
                    heap.set(0, last);
                    siftDown(heap, 0);
                }
                return min;
            }""";

    @Override
    public String slug() {
        return "binary-heap";
    }

    @Override
    public String name() {
        return "Min Binary Heap";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.TREE;
    }

    @Override
    public String subCategory() {
        return "6.3 Advanced Trees";
    }

    @Override
    public int displayOrder() {
        return 22;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Complete binary tree stored in an array satisfying parent <= children.";
    }

    @Override
    public String timeComplexity() {
        return "O(log n) insert/extract";
    }

    @Override
    public String spaceComplexity() {
        return "O(n)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", List.of(20, 15, 30, 5, 10));
    }

    @Override
    public boolean isDsLab() {
        return true;
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] values = TraceInputSupport.extractArray(request, List.of(20, 15, 30, 5, 10), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> heap = new ArrayList<>();
        for (int v : values) {
            siftUpInsert(heap, v, builder);
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                10,
                heapSnapshot(heap, List.of()),
                Map.of("min", heap.get(0)),
                "Min Binary Heap construction complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> insertSingleTrace(List<Integer> existing, int val) {
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> heap = heapifyCopy(existing);
        siftUpInsert(heap, val, builder);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                10,
                heapSnapshot(heap, List.of()),
                Map.of("min", heap.isEmpty() ? null : heap.get(0), "size", heap.size()),
                "Heap insert complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> extractRootTrace(List<Integer> existing) {
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> heap = heapifyCopy(existing);
        int min = heap.get(0);
        int last = heap.remove(heap.size() - 1);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DEQUEUE,
                12,
                heapSnapshot(heap, List.of()),
                Map.of("extractedMin", min, "lastMoved", last),
                "Extract min root " + min);
        if (!heap.isEmpty()) {
            heap.set(0, last);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    14,
                    heapSnapshot(heap, List.of(0)),
                    Map.of("root", last),
                    "Move last element " + last + " to index 0");
            int idx = 0;
            while (true) {
                int left = 2 * idx + 1;
                int right = 2 * idx + 2;
                int smallest = idx;
                if (left < heap.size()) {
                    builder.incrementComparisons();
                    if (heap.get(left) < heap.get(smallest)) {
                        smallest = left;
                    }
                }
                if (right < heap.size()) {
                    builder.incrementComparisons();
                    if (heap.get(right) < heap.get(smallest)) {
                        smallest = right;
                    }
                }
                if (smallest == idx) {
                    break;
                }
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.COMPARE,
                        15,
                        heapSnapshot(heap, List.of(idx, smallest)),
                        Map.of("idx", idx, "smallestChild", smallest),
                        "Compare heap[" + idx + "]=" + heap.get(idx) + " with smaller child heap[" + smallest
                                + "]=" + heap.get(smallest));
                int tmp = heap.get(idx);
                heap.set(idx, heap.get(smallest));
                heap.set(smallest, tmp);
                builder.incrementSwaps();
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.SWAP,
                        15,
                        heapSnapshot(heap, List.of(idx, smallest)),
                        Map.of("swappedA", idx, "swappedB", smallest),
                        "Sift down: swap indices " + idx + " and " + smallest);
                idx = smallest;
            }
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                17,
                heapSnapshot(heap, List.of()),
                Map.of("extracted", min, "size", heap.size()),
                "Extract min complete");
        return builder.build();
    }

    private static List<Integer> heapifyCopy(List<Integer> existing) {
        List<Integer> heap = new ArrayList<>();
        for (int v : existing) {
            heap.add(v);
            int idx = heap.size() - 1;
            while (idx > 0) {
                int parent = (idx - 1) / 2;
                if (heap.get(parent) <= heap.get(idx)) {
                    break;
                }
                int tmp = heap.get(parent);
                heap.set(parent, heap.get(idx));
                heap.set(idx, tmp);
                idx = parent;
            }
        }
        return heap;
    }

    private static void siftUpInsert(List<Integer> heap, int val, TraceBuilder builder) {
        heap.add(val);
        int idx = heap.size() - 1;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.ASSIGN,
                2,
                heapSnapshot(heap, List.of(idx)),
                Map.of("val", val, "idx", idx),
                "Append " + val + " at heap index " + idx);
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    6,
                    heapSnapshot(heap, List.of(parent, idx)),
                    Map.of("parent", parent, "idx", idx),
                    "Compare parent heap[" + parent + "]=" + heap.get(parent) + " and child heap[" + idx + "]="
                            + heap.get(idx));
            if (heap.get(parent) <= heap.get(idx)) {
                break;
            }
            int tmp = heap.get(parent);
            heap.set(parent, heap.get(idx));
            heap.set(idx, tmp);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.SWAP,
                    7,
                    heapSnapshot(heap, List.of(parent, idx)),
                    Map.of("parent", parent, "idx", idx),
                    "Sift up: swap indices " + parent + " and " + idx);
            idx = parent;
        }
    }

    public static Map<String, Object> heapSnapshot(List<Integer> heap, List<Integer> activeIndices) {
        List<Map<String, Object>> nodes = new ArrayList<>(heap.size());
        List<Map<String, Object>> edges = new ArrayList<>();
        for (int i = 0; i < heap.size(); i++) {
            int left = 2 * i + 1;
            int right = 2 * i + 2;
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", i);
            node.put("val", heap.get(i));
            node.put("left", left < heap.size() ? left : null);
            node.put("right", right < heap.size() ? right : null);
            nodes.add(node);
            if (left < heap.size()) {
                edges.add(Map.of("from", i, "to", left, "side", "L"));
            }
            if (right < heap.size()) {
                edges.add(Map.of("from", i, "to", right, "side", "R"));
            }
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("array", List.copyOf(heap));
        snapshot.put("items", List.copyOf(heap));
        snapshot.put("activeIndices", activeIndices != null ? List.copyOf(activeIndices) : List.of());
        snapshot.put("nodes", nodes);
        snapshot.put("edges", edges);
        if (activeIndices != null && !activeIndices.isEmpty()) {
            snapshot.put("activeNode", activeIndices.get(activeIndices.size() - 1));
        }
        return snapshot;
    }
}
