package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class QueueDsTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            class ArrayQueue {
                private final java.util.Deque<Integer> q = new java.util.ArrayDeque<>();
                void enqueue(int val) {
                    q.addLast(val);
                }
                int dequeue() {
                    if (q.isEmpty()) throw new IllegalStateException("Empty");
                    return q.removeFirst();
                }
            }""";

    @Override
    public String slug() {
        return "queue";
    }

    @Override
    public String name() {
        return "Queue (FIFO)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.STACK_QUEUE;
    }

    @Override
    public int displayOrder() {
        return 2;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "First-In-First-Out queue enqueueing at the rear and dequeueing from the front.";
    }

    @Override
    public String timeComplexity() {
        return "O(1) enqueue/dequeue";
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
        return Map.of("arrayInput", List.of(10, 20, 30));
    }

    @Override
    public boolean isDsLab() {
        return true;
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] values = TraceInputSupport.extractArray(request, List.of(10, 20, 30), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> queue = new ArrayList<>();
        for (int v : values) {
            queue.add(v);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ENQUEUE,
                    4,
                    Map.of("items", List.copyOf(queue), "front", 0, "rear", queue.size() - 1),
                    Map.of("val", v, "size", queue.size()),
                    "Enqueue " + v + " at rear");
        }
        if (!queue.isEmpty()) {
            int removed = queue.remove(0);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DEQUEUE,
                    8,
                    Map.of("items", List.copyOf(queue), "front", 0, "rear", queue.size() - 1),
                    Map.of("dequeued", removed, "size", queue.size()),
                    "Dequeue " + removed + " from front");
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                10,
                Map.of("items", List.copyOf(queue)),
                Map.of("size", queue.size()),
                "Queue demo complete");
        return builder.build();
    }
}
