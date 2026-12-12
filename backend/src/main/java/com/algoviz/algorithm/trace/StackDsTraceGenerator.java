package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class StackDsTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            class ArrayStack {
                private final int[] data = new int[20];
                private int top = -1;
                void push(int val) {
                    data[++top] = val;
                }
                int pop() {
                    if (top < 0) throw new IllegalStateException("Empty");
                    return data[top--];
                }
            }""";

    @Override
    public String slug() {
        return "stack";
    }

    @Override
    public String name() {
        return "Stack (LIFO)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.STACK_QUEUE;
    }

    @Override
    public int displayOrder() {
        return 1;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Last-In-First-Out stack supporting push and pop at the top pointer.";
    }

    @Override
    public String timeComplexity() {
        return "O(1) push/pop";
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
        List<Integer> stack = new ArrayList<>();
        for (int v : values) {
            stack.add(v);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ENQUEUE,
                    5,
                    Map.of("items", List.copyOf(stack), "top", stack.size() - 1),
                    Map.of("val", v, "top", stack.size() - 1),
                    "Push " + v + " onto stack");
        }
        if (!stack.isEmpty()) {
            int popped = stack.remove(stack.size() - 1);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DEQUEUE,
                    9,
                    Map.of("items", List.copyOf(stack), "top", stack.size() - 1),
                    Map.of("popped", popped, "top", stack.size() - 1),
                    "Pop " + popped + " from top of stack");
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                11,
                Map.of("items", List.copyOf(stack), "top", stack.size() - 1),
                Map.of("size", stack.size()),
                "Stack demo complete");
        return builder.build();
    }
}
